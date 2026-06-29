package tz.co.kobatrust.importer;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.assertEquals;

class VarianceValidatorTest {

    @Test
    void testComputeVariance_ZeroVariance() {
        BigDecimal bookBalance = new BigDecimal("500000.00");
        BigDecimal mKobaBalance = new BigDecimal("500000.00");

        VarianceValidator validator = new VarianceValidator();
        BigDecimal variance = validator.computeVariance(bookBalance, mKobaBalance);

        assertEquals(new BigDecimal("0.00"), variance);
    }

    @Test
    void testComputeVariance_Known_Negative310000() {
        // Known discrepancy from WTF workbook: book is 3M, bank shows 3.31M
        BigDecimal bookBalance = new BigDecimal("3000000.00");
        BigDecimal mKobaBalance = new BigDecimal("3310000.00");

        VarianceValidator validator = new VarianceValidator();
        BigDecimal variance = validator.computeVariance(bookBalance, mKobaBalance);

        // Variance = book - bank = 3M - 3.31M = -310,000 (book is short)
        assertEquals(new BigDecimal("-310000.00"), variance);
    }

    @Test
    void testComputeVariance_PositiveVariance() {
        // Book balance exceeds bank balance (unlikely but possible)
        BigDecimal bookBalance = new BigDecimal("2000000.00");
        BigDecimal mKobaBalance = new BigDecimal("1500000.00");

        VarianceValidator validator = new VarianceValidator();
        BigDecimal variance = validator.computeVariance(bookBalance, mKobaBalance);

        assertEquals(new BigDecimal("500000.00"), variance);
    }
}
