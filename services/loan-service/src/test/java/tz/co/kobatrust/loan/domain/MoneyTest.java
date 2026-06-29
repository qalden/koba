package tz.co.kobatrust.loan.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.loan.domain.value.Money;

public class MoneyTest {

    @Test
    public void moneyOfCreatesInstance() {
        Money money = Money.of(BigDecimal.valueOf(1000));
        assertEquals(0, BigDecimal.valueOf(1000).compareTo(money.getAmount()));
        assertEquals("TZS", money.getCurrency());
    }

    @Test
    public void addMoneyIncreaseAmount() {
        Money m1 = Money.of(BigDecimal.valueOf(1000));
        Money m2 = Money.of(BigDecimal.valueOf(500));
        Money result = m1.add(m2);
        assertEquals(0, BigDecimal.valueOf(1500).compareTo(result.getAmount()));
    }

    @Test
    public void subtractMoneyDecreaseAmount() {
        Money m1 = Money.of(BigDecimal.valueOf(1000));
        Money m2 = Money.of(BigDecimal.valueOf(300));
        Money result = m1.subtract(m2);
        assertEquals(0, BigDecimal.valueOf(700).compareTo(result.getAmount()));
    }

    @Test
    public void multiplyMoneyByFactor() {
        Money money = Money.of(BigDecimal.valueOf(1000));
        Money result = money.multiply(BigDecimal.valueOf(0.05));
        assertEquals(0, BigDecimal.valueOf(50.00).compareTo(result.getAmount()));
    }

    @Test
    public void divideMoneyByDivisor() {
        Money money = Money.of(BigDecimal.valueOf(1000));
        Money result = money.divide(BigDecimal.valueOf(100));
        assertEquals(0, BigDecimal.valueOf(10.00).compareTo(result.getAmount()));
    }

    @Test
    public void isNegativeReturnsTrueForNegativeAmount() {
        Money money = Money.of(BigDecimal.valueOf(-100));
        assertTrue(money.isNegative());
    }

    @Test
    public void isNegativeReturnsFalseForPositiveAmount() {
        Money money = Money.of(BigDecimal.valueOf(100));
        assertFalse(money.isNegative());
    }

    @Test
    public void isPositiveReturnsTrueForPositiveAmount() {
        Money money = Money.of(BigDecimal.valueOf(100));
        assertTrue(money.isPositive());
    }

    @Test
    public void isZeroReturnsTrueForZeroAmount() {
        Money money = Money.of(BigDecimal.ZERO);
        assertTrue(money.isZero());
    }

    @Test
    public void addDifferentCurrenciesThrowsException() {
        Money tzs = Money.of(BigDecimal.valueOf(1000), "TZS");
        Money usd = Money.of(BigDecimal.valueOf(1000), "USD");
        assertThrows(IllegalArgumentException.class, () -> tzs.add(usd));
    }

    @Test
    public void multiplyNullFactorThrowsException() {
        Money money = Money.of(BigDecimal.valueOf(1000));
        assertThrows(IllegalArgumentException.class, () -> money.multiply(null));
    }

    @Test
    public void divideByZeroThrowsException() {
        Money money = Money.of(BigDecimal.valueOf(1000));
        assertThrows(IllegalArgumentException.class, () -> money.divide(BigDecimal.ZERO));
    }
}
