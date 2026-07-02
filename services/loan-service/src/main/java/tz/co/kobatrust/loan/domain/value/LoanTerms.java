package tz.co.kobatrust.loan.domain.value;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Value object representing loan terms.
 */
public final class LoanTerms {

    /** Principal amount. */
    private final Money principal;

    /** Interest rate percent. */
    private final BigDecimal interestRatePercent;

    /** Cycle days. */
    private final int cycleDays;

    /** Disbursement date. */
    private final LocalDate disbursementDate;

    /** End date. */
    private final LocalDate endDate;

    public LoanTerms(
        Money principal,
        BigDecimal interestRatePercent,
        int cycleDays,
        LocalDate disbursementDate,
        LocalDate endDate
    ) {
        Objects.requireNonNull(principal, "Principal cannot be null");
        Objects.requireNonNull(interestRatePercent, "Interest rate cannot be null");
        Objects.requireNonNull(disbursementDate, "Disbursement date cannot be null");
        Objects.requireNonNull(endDate, "End date cannot be null");

        if (principal.isNegative()) {
            throw new IllegalArgumentException("Principal cannot be negative");
        }
        if (interestRatePercent.signum() <= 0) {
            throw new IllegalArgumentException("Interest rate must be positive");
        }
        if (cycleDays <= 0) {
            throw new IllegalArgumentException("Cycle days must be positive");
        }
        if (!endDate.isAfter(disbursementDate)) {
            throw new IllegalArgumentException("End date must be after disbursement date");
        }

        this.principal = principal;
        this.interestRatePercent = interestRatePercent;
        this.cycleDays = cycleDays;
        this.disbursementDate = disbursementDate;
        this.endDate = endDate;
    }

    public Money getPrincipal() {
        return principal;
    }

    public BigDecimal getInterestRatePercent() {
        return interestRatePercent;
    }

    public int getCycleDays() {
        return cycleDays;
    }

    public LocalDate getDisbursementDate() {
        return disbursementDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public int daysOverdue(LocalDate asOf) {
        if (asOf.isBefore(endDate) || asOf.equals(endDate)) {
            return 0;
        }
        return (int) ChronoUnit.DAYS.between(endDate, asOf);
    }

    public boolean isOverdue(LocalDate asOf) {
        return asOf.isAfter(endDate);
    }

    public Money calculateMonthlyInterest() {
        return principal.multiply(interestRatePercent.divide(BigDecimal.valueOf(100)));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LoanTerms that = (LoanTerms) o;
        return cycleDays == that.cycleDays &&
            Objects.equals(principal, that.principal) &&
            Objects.equals(interestRatePercent, that.interestRatePercent) &&
            Objects.equals(disbursementDate, that.disbursementDate) &&
            Objects.equals(endDate, that.endDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(principal, interestRatePercent, cycleDays, disbursementDate, endDate);
    }

    @Override
    public String toString() {
        return "LoanTerms{" +
            "principal=" + principal +
            ", interestRatePercent=" + interestRatePercent +
            ", cycleDays=" + cycleDays +
            ", disbursementDate=" + disbursementDate +
            ", endDate=" + endDate +
            '}';
    }
}
