package tz.co.kobatrust.loan.domain.value;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Value object representing money amount with currency.
 */
public final class Money implements Serializable {

    /** Default currency. */
    private static final String DEFAULT_CURRENCY = "TZS";

    /** Scale for money amounts. */
    private static final int SCALE = 2;

    /** Amount. */
    private final BigDecimal amount;

    /** Currency. */
    private final String currency;

    private Money(BigDecimal amount, String currency) {
        if (amount == null || currency == null) {
            throw new IllegalArgumentException("Amount and currency cannot be null");
        }
        this.amount = amount.setScale(SCALE, RoundingMode.HALF_UP);
        this.currency = currency;
    }

    public static Money of(BigDecimal amount) {
        return new Money(amount, DEFAULT_CURRENCY);
    }

    public static Money of(BigDecimal amount, String currency) {
        return new Money(amount, currency);
    }

    public Money add(Money other) {
        if (!this.currency.equals(other.currency)) {
            throw new IllegalArgumentException("Cannot add different currencies");
        }
        return new Money(this.amount.add(other.amount), this.currency);
    }

    public Money subtract(Money other) {
        if (!this.currency.equals(other.currency)) {
            throw new IllegalArgumentException("Cannot subtract different currencies");
        }
        return new Money(this.amount.subtract(other.amount), this.currency);
    }

    public Money multiply(BigDecimal factor) {
        if (factor == null) {
            throw new IllegalArgumentException("Factor cannot be null");
        }
        return new Money(this.amount.multiply(factor), this.currency);
    }

    public Money divide(BigDecimal divisor) {
        if (divisor == null || divisor.signum() == 0) {
            throw new IllegalArgumentException("Divisor cannot be null or zero");
        }
        return new Money(this.amount.divide(divisor, SCALE, RoundingMode.HALF_UP), this.currency);
    }

    public boolean isNegative() {
        return this.amount.signum() < 0;
    }

    public boolean isPositive() {
        return this.amount.signum() > 0;
    }

    public boolean isZero() {
        return this.amount.signum() == 0;
    }

    public BigDecimal getAmount() {
        return this.amount;
    }

    public String getCurrency() {
        return this.currency;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Money money = (Money) o;
        return Objects.equals(amount, money.amount) &&
            Objects.equals(currency, money.currency);
    }

    @Override
    public int hashCode() {
        return Objects.hash(amount, currency);
    }

    @Override
    public String toString() {
        return currency + " " + amount;
    }
}
