package ca.yorku.eecs4413.fritzev.service.order;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

// Sales tax on a cart or order: one store-wide rate (Ontario HST, 13%, by default), rounded to the cent.
// The same rule prices the cart, the checkout review and the amount sent to the payment gateway.
@Component
public class TaxPolicy {

    private final BigDecimal rate;
    private final String label;

    public TaxPolicy(@Value("${fritzev.tax.rate:0.13}") BigDecimal rate,
                     @Value("${fritzev.tax.label:HST}") String label) {
        if (rate.signum() < 0 || rate.compareTo(BigDecimal.ONE) >= 0) {
            throw new IllegalArgumentException("fritzev.tax.rate must be between 0 and 1, was " + rate);
        }
        this.rate = rate;
        this.label = label;
    }

    public BigDecimal rate() { return rate; }

    public String label() { return label; }

    public BigDecimal taxOn(BigDecimal subtotal) {
        return subtotal.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal totalWithTax(BigDecimal subtotal) {
        return subtotal.setScale(2, RoundingMode.HALF_UP).add(taxOn(subtotal));
    }
}
