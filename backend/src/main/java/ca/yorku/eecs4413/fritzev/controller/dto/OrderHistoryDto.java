package ca.yorku.eecs4413.fritzev.controller.dto;

import ca.yorku.eecs4413.fritzev.domain.Order;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Customer-safe order receipt; payment credentials are never part of this response. */
public record OrderHistoryDto(
        Long orderId,
        String status,
        BigDecimal subtotal,
        BigDecimal tax,
        BigDecimal total,
        LocalDateTime createdAt,
        List<OrderLineDto> items) {

    // The order stores what was charged; the subtotal is the sum of its lines and tax is the difference
    // (zero for orders placed before tax was added).
    public static OrderHistoryDto from(Order order) {
        List<OrderLineDto> lines = order.getItems().stream().map(OrderLineDto::from).toList();
        BigDecimal subtotal = lines.stream()
                .map(line -> line.unitPrice().multiply(BigDecimal.valueOf(line.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal tax = order.getTotal().subtract(subtotal).max(BigDecimal.ZERO);
        return new OrderHistoryDto(order.getId(), order.getStatus().name(), subtotal, tax, order.getTotal(),
                order.getCreatedAt(), lines);
    }
}
