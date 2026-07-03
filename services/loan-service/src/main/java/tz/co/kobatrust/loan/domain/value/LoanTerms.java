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

    /**
     * Constructs a new LoanTerms value object.
     *
     * @param principal the loan principal amount
     * @param interestRatePercent the interest rate as a percentage
     * @param cycleDays the cycle length in days
     * @param disbursementDate the loan disbursement date
     * @param endDate the loan end date
     * @throws IllegalArgumentException if any parameter is invalid
     */
    // CHECKSTYLE.OFF: HiddenField - Constructor parameters necessarily hide fields
    public LoanTerms(
        final Money principal,
        final BigDecimal interestRatePercent,
        final int cycleDays,
        final LocalDate disbursementDate,
        final LocalDate endDate
    ) {
        // CHECKSTYLE.ON: HiddenField
        Objects.requireNonNull(
            principal,
            "Principal cannot be null"
        );
        Objects.requireNonNull(
            interestRatePercent,
            "Interest rate cannot be null"
        );
        Objects.requireNonNull(
            disbursementDate,
            "Disbursement date cannot be null"
        );
        Objects.requireNonNull(endDate, "End date cannot be null");

        if (principal.isNegative()) {
            throw new IllegalArgumentException(
                "Principal cannot be negative"
            );
        }
        if (interestRatePercent.signum() <= 0) {
            throw new IllegalArgumentException(
                "Interest rate must be positive"
            );
        }
        if (cycleDays <= 0) {
            throw new IllegalArgumentException(
                "Cycle days must be positive"
            );
        }
        if (!endDate.isAfter(disbursementDate)) {
            throw new IllegalArgumentException(
                "End date must be after disbursement date"
            );
        }

        this.principal = principal;
        this.interestRatePercent = interestRatePercent;
        this.cycleDays = cycleDays;
        this.disbursementDate = disbursementDate;
        this.endDate = endDate;
    }

    /**
     * Gets the loan principal amount.
     *
     * @return the principal
     */
    public Money getPrincipal() {
        return principal;
    }

    /**
     * Gets the interest rate as a percentage.
     *
     * @return the interest rate percent
     */
    public BigDecimal getInterestRatePercent() {
        return interestRatePercent;
    }

    /**
     * Gets the cycle length in days.
     *
     * @return the cycle days
     */
    public int getCycleDays() {
        return cycleDays;
    }

    /**
     * Gets the loan disbursement date.
     *
     * @return the disbursement date
     */
    public LocalDate getDisbursementDate() {
        return disbursementDate;
    }

    /**
     * Gets the loan end date.
     *
     * @return the end date
     */
    public LocalDate getEndDate() {
        return endDate;
    }

    /**
     * Calculates the number of days overdue as of a given date.
     *
     * @param asOf the date to check
     * @return the number of days overdue, or 0 if not overdue
     */
    public int daysOverdue(final LocalDate asOf) {
        if (asOf.isBefore(endDate) || asOf.equals(endDate)) {
            return 0;
        }
        return (int) ChronoUnit.DAYS.between(endDate, asOf);
    }

    /**
     * Checks if this loan is overdue as of a given date.
     *
     * @param asOf the date to check
     * @return true if overdue, false otherwise
     */
    public boolean isOverdue(final LocalDate asOf) {
        return asOf.isAfter(endDate);
    }

    /**
     * Calculates the monthly interest amount.
     *
     * @return the monthly interest
     */
    public Money calculateMonthlyInterest() {
        final int percentDivisor = 100;
        return principal.multiply(
            interestRatePercent.divide(
                BigDecimal.valueOf(percentDivisor)
            )
        );
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        LoanTerms that = (LoanTerms) o;
        return cycleDays == that.cycleDays
            && Objects.equals(principal, that.principal)
            && Objects.equals(interestRatePercent, that.interestRatePercent)
            && Objects.equals(disbursementDate, that.disbursementDate)
            && Objects.equals(endDate, that.endDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
            principal,
            interestRatePercent,
            cycleDays,
            disbursementDate,
            endDate
        );
    }

    @Override
    public String toString() {
        return "LoanTerms{"
            + "principal=" + principal
            + ", interestRatePercent=" + interestRatePercent
            + ", cycleDays=" + cycleDays
            + ", disbursementDate=" + disbursementDate
            + ", endDate=" + endDate
            + '}';
    }
}
