package ca.yorku.eecs4413.fritzev.service.order;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TaxPolicyTests {

    private final TaxPolicy hst = new TaxPolicy(new BigDecimal("0.13"), "HST");

    @Test
    void addsThirteenPercentRoundedToTheCent() {
        assertEquals(new BigDecimal("7278.70"), hst.taxOn(new BigDecimal("55990.00")));
        assertEquals(new BigDecimal("63268.70"), hst.totalWithTax(new BigDecimal("55990.00")));
        // 19.99 * 0.13 = 2.5987 -> 2.60
        assertEquals(new BigDecimal("2.60"), hst.taxOn(new BigDecimal("19.99")));
        assertEquals(new BigDecimal("0.00"), hst.taxOn(BigDecimal.ZERO));
    }

    @Test
    void zeroRateChargesNoTax() {
        TaxPolicy none = new TaxPolicy(BigDecimal.ZERO, "Tax");
        assertEquals(new BigDecimal("100.00"), none.totalWithTax(new BigDecimal("100")));
    }

    @Test
    void rejectsImpossibleRates() {
        assertThrows(IllegalArgumentException.class, () -> new TaxPolicy(new BigDecimal("-0.01"), "HST"));
        assertThrows(IllegalArgumentException.class, () -> new TaxPolicy(new BigDecimal("13"), "HST"));
    }
}
