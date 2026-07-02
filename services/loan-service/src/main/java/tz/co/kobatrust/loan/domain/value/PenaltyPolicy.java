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

    public PenaltyPolicy(Money flatFeeAmount, BigDecimal percentageOfPrincipal) {
        Objects.requireNonNull(flatFeeAmount, "Flat fee amount cannot be null");
        Objects.requireNonNull(percentageOfPrincipal, "Percentage cannot be null");

        if (percentageOfPrincipal.signum() < 0) {
            throw new IllegalArgumentException("Percentage cannot be negative");
        }

        this.flatFeeAmount = flatFeeAmount;
        this.percentageOfPrincipal = percentageOfPrincipal;
    }

    public Money calculatePenalty(Money principal, int daysOverdue, int cycleDays) {
        if (daysOverdue <= 0) {
            return Money.of(BigDecimal.ZERO);
        }

        int cyclesOverdue = Math.max(1, (daysOverdue + cycleDays - 1) / cycleDays);

        Money percentagePenalty = principal.multiply(
            percentageOfPrincipal.divide(BigDecimal.valueOf(100))
        );
        Money totalPerCycle = flatFeeAmount.add(percentagePenalty);

        return totalPerCycle.multiply(BigDecimal.valueOf(cyclesOverdue));
    }

    public Money getFlatFeeAmount() {
        return flatFeeAmount;
    }

    public BigDecimal getPercentageOfPrincipal() {
        return percentageOfPrincipal;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PenaltyPolicy that = (PenaltyPolicy) o;
        return Objects.equals(flatFeeAmount, that.flatFeeAmount) &&
            Objects.equals(percentageOfPrincipal, that.percentageOfPrincipal);
    }

    @Override
    public int hashCode() {
        return Objects.hash(flatFeeAmount, percentageOfPrincipal);
    }

    @Override
    public String toString() {
        return "PenaltyPolicy{" +
            "flatFeeAmount=" + flatFeeAmount +
            ", percentageOfPrincipal=" + percentageOfPrincipal +
            '}';
    }
}
