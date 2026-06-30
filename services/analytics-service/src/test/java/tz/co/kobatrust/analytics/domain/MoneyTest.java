package tz.co.kobatrust.analytics.domain;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analytics.domain.value.Money;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

public class MoneyTest {

    @Test
    public void moneyCreationWithValidAmount() {
        Money money = Money.of(BigDecimal.valueOf(1000));
        assertEquals(BigDecimal.valueOf(1000), money.getAmount());
        assertEquals("TZS", money.getCurrency());
    }

    @Test
    public void moneyAddition() {
        Money m1 = Money.of(BigDecimal.valueOf(1000));
        Money m2 = Money.of(BigDecimal.valueOf(500));
        Money result = m1.add(m2);
        assertEquals(BigDecimal.valueOf(1500), result.getAmount());
    }

    @Test
    public void moneySubtraction() {
        Money m1 = Money.of(BigDecimal.valueOf(1000));
        Money m2 = Money.of(BigDecimal.valueOf(300));
        Money result = m1.subtract(m2);
        assertEquals(BigDecimal.valueOf(700), result.getAmount());
    }

    @Test
    public void moneySubtractionCanProduceNegativeResult() {
        Money m1 = Money.of(BigDecimal.valueOf(100));
        Money m2 = Money.of(BigDecimal.valueOf(500));
        Money result = m1.subtract(m2);
        assertTrue(result.isNegative());
        assertEquals(BigDecimal.valueOf(-400), result.getAmount());
    }

    @Test
    public void moneyMultiplication() {
        Money money = Money.of(BigDecimal.valueOf(1000));
        Money result = money.multiply(BigDecimal.valueOf(0.05));
        assertEquals(0, result.getAmount().compareTo(BigDecimal.valueOf(50)));
    }

    @Test
    public void moneyZero() {
        Money zero = Money.zero();
        assertTrue(zero.isZero());
        assertFalse(zero.isPositive());
    }

    @Test
    public void moneyCanBeNegative() {
        Money negative = Money.of(BigDecimal.valueOf(-100));
        assertTrue(negative.isNegative());
        assertFalse(negative.isPositive());
    }

    @Test
    public void moneyEquality() {
        Money m1 = Money.of(BigDecimal.valueOf(1000));
        Money m2 = Money.of(BigDecimal.valueOf(1000));
        assertEquals(m1, m2);
    }

    @Test
    public void moneyEqualityIgnoresScale() {
        Money m1 = Money.of(BigDecimal.valueOf(1000)).divide(BigDecimal.valueOf(2)); // 500.00
        Money m2 = Money.of(BigDecimal.valueOf(500)); // 500
        assertEquals(m1, m2); // must be equal despite different scales
    }

    @Test
    public void blankCurrencyThrowsException() {
        assertThrows(IllegalArgumentException.class,
            () -> Money.of(BigDecimal.valueOf(1000), ""));
    }

    @Test
    public void whitespaceOnlyCurrencyThrowsException() {
        assertThrows(IllegalArgumentException.class,
            () -> Money.of(BigDecimal.valueOf(1000), "  "));
    }
}
