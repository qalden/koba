package tz.co.kobatrust.loan.domain.value;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Value object representing penalty policy.
 */
public final class PenaltyPolicy {

    /** Flat fee amount. */
    private final Money flatFeeAmount;

    /** Percentage of principal. */
    private final BigDecimal percentageOfPrincipal;

    // CHECKSTYLE.OFF: HiddenField
    /**
     * Constructs a new PenaltyPolicy value object.
     *
     * @param flatFeeAmount the flat fee amount
     * @param percentageOfPrincipal the penalty percentage of principal
     * @throws IllegalArgumentException if percentage is negative
     */
    public PenaltyPolicy(
        final Money flatFeeAmount,
        final BigDecimal percentageOfPrincipal
    ) {
        Objects.requireNonNull(
            flatFeeAmount,
            "Flat fee amount cannot be null"
        );
        Objects.requireNonNull(
            percentageOfPrincipal,
            "Percentage cannot be null"
        );

        if (percentageOfPrincipal.signum() < 0) {
            throw new IllegalArgumentException(
                "Percentage cannot be negative"
            );
        }

        this.flatFeeAmount = flatFeeAmount;
        this.percentageOfPrincipal = percentageOfPrincipal;
    }
    // CHECKSTYLE.ON: HiddenField

    /**
     * Calculates the penalty amount for a given overdue period.
     *
     * @param principal the loan principal amount
     * @param daysOverdue the number of days overdue
     * @param cycleDays the cycle length in days
     * @return the calculated penalty amount
     */
    public Money calculatePenalty(
        final Money principal,
        final int daysOverdue,
        final int cycleDays
    ) {
        if (daysOverdue <= 0) {
            return Money.of(BigDecimal.ZERO);
        }

        final int minCycles = 1;
        final int percentDivisor = 100;
        int cyclesOverdue = Math.max(
            minCycles,
            (daysOverdue + cycleDays - 1) / cycleDays
        );

        Money percentagePenalty = principal.multiply(
            percentageOfPrincipal.divide(
                BigDecimal.valueOf(percentDivisor)
            )
        );
        Money totalPerCycle = flatFeeAmount.add(percentagePenalty);

        return totalPerCycle.multiply(
            BigDecimal.valueOf(cyclesOverdue)
        );
    }

    /**
     * Gets the flat fee amount.
     *
     * @return the flat fee amount
     */
    public Money getFlatFeeAmount() {
        return flatFeeAmount;
    }

    /**
     * Gets the penalty percentage of principal.
     *
     * @return the percentage of principal
     */
    public BigDecimal getPercentageOfPrincipal() {
        return percentageOfPrincipal;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        PenaltyPolicy that = (PenaltyPolicy) o;
        return Objects.equals(flatFeeAmount, that.flatFeeAmount)
            && Objects.equals(
                percentageOfPrincipal,
                that.percentageOfPrincipal
            );
    }

    @Override
    public int hashCode() {
        return Objects.hash(flatFeeAmount, percentageOfPrincipal);
    }

    @Override
    public String toString() {
        return "PenaltyPolicy{"
            + "flatFeeAmount=" + flatFeeAmount
            + ", percentageOfPrincipal=" + percentageOfPrincipal
            + '}';
    }
}
