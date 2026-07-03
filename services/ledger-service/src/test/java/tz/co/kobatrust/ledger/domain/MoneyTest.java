package tz.co.kobatrust.ledger.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.ledger.domain.value.Money;

public class MoneyTest {

    @Test
    public void moneyOfCreatesWithDefaultCurrency() {
        Money money = Money.of(BigDecimal.valueOf(100));
        assertEquals("TZS", money.getCurrency());
        assertEquals(0, BigDecimal.valueOf(100).compareTo(money.getAmount()));
    }

    @Test
    public void moneyAdditionWorks() {
        Money money1 = Money.of(BigDecimal.valueOf(100));
        Money money2 = Money.of(BigDecimal.valueOf(50));

        Money result = money1.add(money2);

        assertEquals(0, BigDecimal.valueOf(150).compareTo(result.getAmount()));
    }

    @Test
    public void moneySubtractionWorks() {
        Money money1 = Money.of(BigDecimal.valueOf(100));
        Money money2 = Money.of(BigDecimal.valueOf(30));

        Money result = money1.subtract(money2);

        assertEquals(0, BigDecimal.valueOf(70).compareTo(result.getAmount()));
    }

    @Test
    public void moneyIsNegativeDetectsNegativeAmount() {
        Money negativeMoney = Money.of(BigDecimal.valueOf(-100));
        assertTrue(negativeMoney.isNegative());
    }

    @Test
    public void moneyThrowsExceptionWhenAddingDifferentCurrencies() {
        Money tzsMoney = Money.of(BigDecimal.valueOf(100), "TZS");
        Money usdMoney = Money.of(BigDecimal.valueOf(100), "USD");

        assertThrows(IllegalArgumentException.class, () -> tzsMoney.add(usdMoney));
    }

    @Test
    public void moneyIsPositiveDetectsPositiveAmount() {
        Money positiveMoney = Money.of(BigDecimal.valueOf(100));
        assertTrue(positiveMoney.isPositive());
    }

    @Test
    public void moneyIsZeroDetectsZeroAmount() {
        Money zeroMoney = Money.of(BigDecimal.ZERO);
        assertTrue(zeroMoney.isZero());
    }

    @Test
    public void moneyThrowsExceptionWhenSubtractingDifferentCurrencies() {
        Money tzsMoney = Money.of(BigDecimal.valueOf(100), "TZS");
        Money usdMoney = Money.of(BigDecimal.valueOf(50), "USD");

        assertThrows(IllegalArgumentException.class, () -> tzsMoney.subtract(usdMoney));
    }

    @Test
    public void moneyEqualsWorksCorrectly() {
        Money money1 = Money.of(BigDecimal.valueOf(100), "TZS");
        Money money2 = Money.of(BigDecimal.valueOf(100), "TZS");
        Money money3 = Money.of(BigDecimal.valueOf(50), "TZS");

        assertEquals(money1, money2);
        assertNotEquals(money1, money3);
    }
}
