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

    /**
     * Private constructor for Money.
     *
     * @param amount the monetary amount
     * @param currency the currency code
     */
    // CHECKSTYLE.OFF: HiddenField - Constructor parameters necessarily hide fields
    private Money(
        final BigDecimal amount,
        final String currency
    ) {
        // CHECKSTYLE.ON: HiddenField
        if (amount == null || currency == null) {
            throw new IllegalArgumentException(
                "Amount and currency cannot be null"
            );
        }
        this.amount = amount.setScale(SCALE, RoundingMode.HALF_UP);
        this.currency = currency;
    }

    /**
     * Creates a Money instance with default currency (TZS).
     *
     * @param amount the monetary amount
     * @return a new Money instance
     */
    public static Money of(final BigDecimal amount) {
        return new Money(amount, DEFAULT_CURRENCY);
    }

    /**
     * Creates a Money instance with specified currency.
     *
     * @param amount the monetary amount
     * @param currency the currency code
     * @return a new Money instance
     */
    public static Money of(final BigDecimal amount, final String currency) {
        return new Money(amount, currency);
    }

    /**
     * Adds another Money value to this Money.
     *
     * @param other the Money to add
     * @return a new Money instance with the sum
     * @throws IllegalArgumentException if currencies differ
     */
    public Money add(final Money other) {
        if (!this.currency.equals(other.currency)) {
            throw new IllegalArgumentException(
                "Cannot add different currencies"
            );
        }
        return new Money(
            this.amount.add(other.amount),
            this.currency
        );
    }

    /**
     * Subtracts another Money value from this Money.
     *
     * @param other the Money to subtract
     * @return a new Money instance with the difference
     * @throws IllegalArgumentException if currencies differ
     */
    public Money subtract(final Money other) {
        if (!this.currency.equals(other.currency)) {
            throw new IllegalArgumentException(
                "Cannot subtract different currencies"
            );
        }
        return new Money(
            this.amount.subtract(other.amount),
            this.currency
        );
    }

    /**
     * Multiplies this Money by a factor.
     *
     * @param factor the multiplication factor
     * @return a new Money instance with the product
     * @throws IllegalArgumentException if factor is null
     */
    public Money multiply(final BigDecimal factor) {
        if (factor == null) {
            throw new IllegalArgumentException("Factor cannot be null");
        }
        return new Money(
            this.amount.multiply(factor),
            this.currency
        );
    }

    /**
     * Divides this Money by a divisor.
     *
     * @param divisor the division divisor
     * @return a new Money instance with the quotient
     * @throws IllegalArgumentException if divisor is null or zero
     */
    public Money divide(final BigDecimal divisor) {
        if (divisor == null || divisor.signum() == 0) {
            throw new IllegalArgumentException(
                "Divisor cannot be null or zero"
            );
        }
        return new Money(
            this.amount.divide(
                divisor,
                SCALE,
                RoundingMode.HALF_UP
            ),
            this.currency
        );
    }

    /**
     * Checks if this Money is negative.
     *
     * @return true if negative, false otherwise
     */
    public boolean isNegative() {
        return this.amount.signum() < 0;
    }

    /**
     * Checks if this Money is positive.
     *
     * @return true if positive, false otherwise
     */
    public boolean isPositive() {
        return this.amount.signum() > 0;
    }

    /**
     * Checks if this Money is zero.
     *
     * @return true if zero, false otherwise
     */
    public boolean isZero() {
        return this.amount.signum() == 0;
    }

    /**
     * Gets the monetary amount.
     *
     * @return the amount
     */
    public BigDecimal getAmount() {
        return this.amount;
    }

    /**
     * Gets the currency code.
     *
     * @return the currency
     */
    public String getCurrency() {
        return this.currency;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Money money = (Money) o;
        return Objects.equals(amount, money.amount)
            && Objects.equals(currency, money.currency);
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
