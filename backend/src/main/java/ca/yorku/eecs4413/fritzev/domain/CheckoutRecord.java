package ca.yorku.eecs4413.fritzev.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Durable, user-bound checkout state. It contains no payment credentials. */
@Entity
@Table(name = "checkout_records")
public class CheckoutRecord {
    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Long cartId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private CheckoutStatus status = CheckoutStatus.SHIPPING_PENDING;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quotedTotal;

    @Column(nullable = false, length = 64)
    private String quoteFingerprint;

    @Column(nullable = false)
    private boolean priceChanged;

    @Column(nullable = false)
    private boolean priceAccepted;

    @Column(length = 120)
    private String shipStreet;

    @Column(length = 60)
    private String shipCity;

    @Column(length = 40)
    private String shipProvince;

    @Column(length = 40)
    private String shipCountry;

    @Column(length = 12)
    private String shipPostalCode;

    @Column(length = 20)
    private String shipPhone;

    @Column(unique = true)
    private Long orderId;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Version
    private long version;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getCartId() { return cartId; }
    public void setCartId(Long cartId) { this.cartId = cartId; }
    public CheckoutStatus getStatus() { return status; }
    public void setStatus(CheckoutStatus status) { this.status = status; }
    public BigDecimal getQuotedTotal() { return quotedTotal; }
    public void setQuotedTotal(BigDecimal quotedTotal) { this.quotedTotal = quotedTotal; }
    public String getQuoteFingerprint() { return quoteFingerprint; }
    public void setQuoteFingerprint(String quoteFingerprint) { this.quoteFingerprint = quoteFingerprint; }
    public boolean isPriceChanged() { return priceChanged; }
    public void setPriceChanged(boolean priceChanged) { this.priceChanged = priceChanged; }
    public boolean isPriceAccepted() { return priceAccepted; }
    public void setPriceAccepted(boolean priceAccepted) { this.priceAccepted = priceAccepted; }
    public String getShipStreet() { return shipStreet; }
    public void setShipStreet(String shipStreet) { this.shipStreet = shipStreet; }
    public String getShipCity() { return shipCity; }
    public void setShipCity(String shipCity) { this.shipCity = shipCity; }
    public String getShipProvince() { return shipProvince; }
    public void setShipProvince(String shipProvince) { this.shipProvince = shipProvince; }
    public String getShipCountry() { return shipCountry; }
    public void setShipCountry(String shipCountry) { this.shipCountry = shipCountry; }
    public String getShipPostalCode() { return shipPostalCode; }
    public void setShipPostalCode(String shipPostalCode) { this.shipPostalCode = shipPostalCode; }
    public String getShipPhone() { return shipPhone; }
    public void setShipPhone(String shipPhone) { this.shipPhone = shipPhone; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public long getVersion() { return version; }
}
