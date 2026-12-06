package ca.yorku.eecs4413.fritzev.service.order;

import ca.yorku.eecs4413.fritzev.controller.dto.*;
import ca.yorku.eecs4413.fritzev.dao.*;
import ca.yorku.eecs4413.fritzev.domain.*;
import ca.yorku.eecs4413.fritzev.exception.*;
import ca.yorku.eecs4413.fritzev.integration.payment.PaymentGateway;
import ca.yorku.eecs4413.fritzev.integration.payment.PaymentResult;
import ca.yorku.eecs4413.fritzev.service.cart.CartService;
import ca.yorku.eecs4413.fritzev.service.configurator.ConfiguratorService;
import ca.yorku.eecs4413.fritzev.service.account.AccountService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** Coordinates durable checkout state, locked inventory, mock payment and exactly-once order creation. */
@Service
public class CheckoutServiceImpl implements CheckoutService {
    private final OrderDAO orderDAO;
    private final VehicleDAO vehicleDAO;
    private final CartService cartService;
    private final PaymentGateway paymentGateway;
    private final CartDAO cartDAO;
    private final UserDAO userDAO;
    private final AccountService accountService;
    private final VisitEventDAO visitEventDAO;
    private final CheckoutRecordDAO checkoutDAO;
    private final ConfiguratorService configuratorService;
    private final TaxPolicy taxPolicy;

    @Value("${fritzev.checkout.enabled:true}")
    private boolean checkoutEnabled;

    public CheckoutServiceImpl(OrderDAO orderDAO, VehicleDAO vehicleDAO, CartService cartService,
                               PaymentGateway paymentGateway, CartDAO cartDAO, UserDAO userDAO,
                               AccountService accountService, VisitEventDAO visitEventDAO,
                               CheckoutRecordDAO checkoutDAO, ConfiguratorService configuratorService,
                               TaxPolicy taxPolicy) {
        this.taxPolicy = taxPolicy;
        this.orderDAO = orderDAO;
        this.vehicleDAO = vehicleDAO;
        this.cartService = cartService;
        this.paymentGateway = paymentGateway;
        this.cartDAO = cartDAO;
        this.userDAO = userDAO;
        this.accountService = accountService;
        this.visitEventDAO = visitEventDAO;
        this.checkoutDAO = checkoutDAO;
        this.configuratorService = configuratorService;
    }

    @Override
    @Transactional
    public CheckoutSummaryDto startCheckout(Long userId, String sessionToken) {
        requireCheckoutEnabled();
        CartDto displayed = cartService.getCart(userId, sessionToken);
        if (displayed.items().isEmpty()) throw new BadRequestException("Cart is empty");
        if (displayed.hasUnavailableItems()) throw new ConflictException("One or more cart items are no longer available");

        Cart cart = cartDAO.findByIdForUpdate(displayed.cartId())
                .orElseThrow(() -> new BadRequestException("Cart is empty"));
        if (cart.getUser() == null || !cart.getUser().getId().equals(userId)) {
            throw new ForbiddenException("Cart does not belong to this user");
        }

        boolean priceChanged = false;
        for (CartItem item : cart.getItems()) {
            BigDecimal currentPrice = currentUnitPrice(item);
            priceChanged |= item.getUnitPrice().compareTo(currentPrice) != 0;
            item.setUnitPrice(currentPrice);
        }
        BigDecimal total = total(cart.getItems());
        String checkoutId = UUID.randomUUID().toString();
        CheckoutRecord checkout = new CheckoutRecord();
        checkout.setId(checkoutId);
        checkout.setUserId(userId);
        checkout.setCartId(cart.getId());
        checkout.setStatus(CheckoutStatus.SHIPPING_PENDING);
        checkout.setQuotedTotal(total);
        checkout.setQuoteFingerprint(fingerprint(cart.getItems(), null));
        checkout.setPriceChanged(priceChanged);
        checkout.setPriceAccepted(!priceChanged);
        checkout.setExpiresAt(LocalDateTime.now().plusMinutes(30));
        checkout.setCreatedAt(LocalDateTime.now());
        checkout.setUpdatedAt(LocalDateTime.now());
        cartDAO.save(cart);
        checkoutDAO.save(checkout);

        AddressDto shipping = null;
        try {
            shipping = accountService.getDefaultShipping(userId);
        } catch (ResourceNotFoundException ignored) {
            // Customers may enter a shipping address during checkout.
        }
        return new CheckoutSummaryDto(checkoutId, cartService.getCart(userId, sessionToken), shipping, priceChanged);
    }

    @Override
    @Transactional
    public void confirmShipping(Long userId, String checkoutId, AddressDto address, boolean acceptPriceChange) {
        requireCheckoutEnabled();
        CheckoutRecord checkout = owned(checkoutId, userId);
        if (checkout.getStatus() == CheckoutStatus.COMPLETED || checkout.getStatus() == CheckoutStatus.PAYMENT_DECLINED) {
            throw new ConflictException("This checkout can no longer be changed; start a new checkout");
        }
        if (checkout.isPriceChanged() && !acceptPriceChange) {
            throw new ConflictException("Review and accept the updated total before confirming shipping");
        }
        checkout.setShipStreet(address.street());
        checkout.setShipCity(address.city());
        checkout.setShipProvince(address.province());
        checkout.setShipCountry(address.country() == null || address.country().isBlank() ? "Canada" : address.country());
        checkout.setShipPostalCode(address.postalCode());
        checkout.setShipPhone(address.phone());
        checkout.setPriceAccepted(acceptPriceChange || !checkout.isPriceChanged());
        checkout.setStatus(CheckoutStatus.SHIPPING_CONFIRMED);
        checkout.setUpdatedAt(LocalDateTime.now());
        checkoutDAO.save(checkout);
    }

    @Override
    @Transactional
    public OrderResultDto placeOrder(Long userId, String checkoutId, CardInfo card) {
        requireCheckoutEnabled();
        CheckoutRecord checkout = owned(checkoutId, userId);
        if (checkout.getStatus() == CheckoutStatus.COMPLETED) {
            throw new ConflictException("Checkout has already been completed");
        }
        if (checkout.getStatus() == CheckoutStatus.PAYMENT_DECLINED) {
            throw new ConflictException("Payment was already attempted; start a new checkout to retry");
        }
        if (checkout.getStatus() != CheckoutStatus.SHIPPING_CONFIRMED) {
            throw new BadRequestException("Shipping address must be confirmed before payment");
        }
        if (checkout.isPriceChanged() && !checkout.isPriceAccepted()) {
            throw new BadRequestException("The updated total must be accepted before payment");
        }
        Cart cart = cartDAO.findByIdForUpdate(checkout.getCartId())
                .orElseThrow(() -> new BadRequestException("Cart is empty"));
        if (cart.getUser() == null || !cart.getUser().getId().equals(userId) || cart.getItems().isEmpty()) {
            throw new BadRequestException("Cart is empty or no longer belongs to this user");
        }

        List<Long> vehicleIds = cart.getItems().stream().map(item -> item.getVehicle().getId()).distinct().sorted().toList();
        Map<Long, Vehicle> lockedVehicles = new HashMap<>();
        for (Long vehicleId : vehicleIds) {
            Vehicle vehicle = vehicleDAO.findByIdForUpdate(vehicleId)
                    .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
            lockedVehicles.put(vehicleId, vehicle);
        }

        Map<Long, Integer> requestedByVehicle = new HashMap<>();
        Map<CartItem, BigDecimal> prices = new IdentityHashMap<>();
        for (CartItem item : cart.getItems()) {
            Vehicle vehicle = lockedVehicles.get(item.getVehicle().getId());
            if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
                throw new ConflictException("Vehicle is no longer available");
            }
            requestedByVehicle.merge(vehicle.getId(), item.getQuantity(), Integer::sum);
            BigDecimal price = currentUnitPrice(item);
            prices.put(item, price);
        }
        for (Map.Entry<Long, Integer> requested : requestedByVehicle.entrySet()) {
            if (requested.getValue() > lockedVehicles.get(requested.getKey()).getQuantity()) {
                throw new ConflictException("Vehicle is no longer available in the requested quantity");
            }
        }
        if (!checkout.getQuoteFingerprint().equals(fingerprint(cart.getItems(), prices))) {
            throw new ConflictException("Cart contents or prices changed; start checkout again to review the total");
        }
        BigDecimal total = cart.getItems().stream()
                .map(item -> prices.get(item).multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.compareTo(checkout.getQuotedTotal()) != 0) {
            throw new ConflictException("Cart total changed; start checkout again to review the total");
        }

        // total is the pre-tax subtotal the customer reviewed; the card is charged that plus sales tax.
        BigDecimal charged = taxPolicy.totalWithTax(total);
        PaymentResult payment = paymentGateway.authorize(card, charged);
        if (!payment.approved()) {
            checkout.setStatus(CheckoutStatus.PAYMENT_DECLINED);
            checkout.setUpdatedAt(LocalDateTime.now());
            checkoutDAO.save(checkout);
            return new OrderResultDto(false, "Credit Card Authorization Failed.", null);
        }

        Order order = new Order();
        order.setUser(userDAO.getReferenceById(userId));
        order.setStatus(OrderStatus.COMPLETED);
        order.setTotal(charged);
        order.setCheckoutId(checkoutId);
        order.setShipStreet(checkout.getShipStreet());
        order.setShipCity(checkout.getShipCity());
        order.setShipProvince(checkout.getShipProvince());
        order.setShipCountry(checkout.getShipCountry());
        order.setShipPostalCode(checkout.getShipPostalCode());

        for (CartItem item : cart.getItems()) {
            Vehicle vehicle = lockedVehicles.get(item.getVehicle().getId());
            OrderItem line = new OrderItem();
            line.setOrder(order);
            line.setVehicle(vehicle);
            line.setQuantity(item.getQuantity());
            line.setUnitPrice(prices.get(item));
            line.setVehicleTitleSnapshot(vehicle.getBrand() + " " + vehicle.getModel());
            line.setModelYearSnapshot(vehicle.getModelYear());
            line.setTrimSnapshot(vehicle.getTrimName());
            line.setOptionsSummary(item.getOptions().stream().sorted(Comparator.comparing(CustomizationOption::getId))
                    .map(CustomizationOption::getName).reduce((a, b) -> a + " / " + b).orElse(null));
            order.getItems().add(line);

            vehicle.setQuantity(vehicle.getQuantity() - item.getQuantity());
            if (vehicle.getQuantity() == 0) vehicle.setStatus(VehicleStatus.SOLD);
            vehicleDAO.save(vehicle);
            VisitEvent event = new VisitEvent();
            event.setUserId(userId);
            event.setVehicleId(vehicle.getId());
            event.setEventType(EventType.PURCHASE);
            visitEventDAO.save(event);
        }
        order = orderDAO.saveAndFlush(order);
        cartService.clearCart(cart.getId());
        checkout.setStatus(CheckoutStatus.COMPLETED);
        checkout.setOrderId(order.getId());
        checkout.setUpdatedAt(LocalDateTime.now());
        checkoutDAO.save(checkout);
        return new OrderResultDto(true, "Order Successfully Completed.", order.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Order> getOrdersByMonth(int year, int month) {
        LocalDateTime from = LocalDate.of(year, month, 1).atStartOfDay();
        return orderDAO.findByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                OrderStatus.COMPLETED, from, from.plusMonths(1));
    }

    private CheckoutRecord owned(String checkoutId, Long userId) {
        CheckoutRecord checkout = checkoutDAO.findLockedById(checkoutId)
                .orElseThrow(() -> new ResourceNotFoundException("Checkout not found"));
        if (!checkout.getUserId().equals(userId)) {
            throw new ForbiddenException("Checkout does not belong to this user");
        }
        if (checkout.getExpiresAt().isBefore(LocalDateTime.now()) && checkout.getStatus() != CheckoutStatus.COMPLETED) {
            throw new ConflictException("Checkout expired; start a new checkout");
        }
        return checkout;
    }

    private BigDecimal currentUnitPrice(CartItem item) {
        List<Long> options = item.getOptions().stream().map(CustomizationOption::getId).sorted().toList();
        return configuratorService.priceConfiguration(item.getVehicle().getId(), options).total();
    }

    private static BigDecimal total(List<CartItem> items) {
        return items.stream().map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String fingerprint(List<CartItem> items, Map<CartItem, BigDecimal> currentPrices) {
        StringBuilder canonical = new StringBuilder();
        items.stream().sorted(Comparator.comparing((CartItem item) -> item.getVehicle().getId())
                        .thenComparing(item -> item.getId() == null ? 0L : item.getId()))
                .forEach(item -> {
                    BigDecimal price = currentPrices == null ? item.getUnitPrice() : currentPrices.get(item);
                    canonical.append(item.getId()).append('|').append(item.getVehicle().getId()).append('|')
                            .append(item.getQuantity()).append('|').append(price.toPlainString()).append('|');
                    item.getOptions().stream().map(CustomizationOption::getId).sorted()
                            .forEach(id -> canonical.append(id).append(','));
                    canonical.append(';');
                });
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

    private void requireCheckoutEnabled() {
        if (!checkoutEnabled) {
            throw new PaymentUnavailableException("Checkout is unavailable until a payment provider is configured");
        }
    }
}
