package tz.co.kobatrust.loan.infrastructure.persistence;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.value.LoanStatus;
import tz.co.kobatrust.loan.domain.value.LoanTerms;
import tz.co.kobatrust.loan.domain.value.Money;
import tz.co.kobatrust.loan.domain.value.PenaltyPolicy;

/**
 * JPA entity for storing loan data in the database.
 */
@Table("loans")
public final class LoanEntity {

    /** Loan ID. */
    @Id
    private UUID id;

    /** Borrower ID. */
    @Column("borrower_id")
    private UUID borrowerId;

    /** Group ID. */
    @Column("group_id")
    private UUID groupId;

    /** Principal amount. */
    @Column("principal")
    private BigDecimal principal;

    /** Interest rate percent. */
    @Column("interest_rate_percent")
    private BigDecimal interestRatePercent;

    /** Cycle days. */
    @Column("cycle_days")
    private Integer cycleDays;

    /** Disbursement date. */
    @Column("disbursement_date")
    private LocalDate disbursementDate;

    /** End date. */
    @Column("end_date")
    private LocalDate endDate;

    /** Penalty flat fee. */
    @Column("penalty_flat_fee")
    private BigDecimal penaltyFlatFee;

    /** Penalty percentage. */
    @Column("penalty_percentage")
    private BigDecimal penaltyPercentage;

    /** Total interest due. */
    @Column("total_interest_due")
    private BigDecimal totalInterestDue;

    /** Total penalties due. */
    @Column("total_penalties_due")
    private BigDecimal totalPenaltiesDue;

    /** Total repaid. */
    @Column("total_repaid")
    private BigDecimal totalRepaid;

    /** Loan status. */
    @Column("status")
    private String status;

    /**
     * No-arg constructor for R2DBC.
     */
        @SuppressWarnings("checkstyle:ParameterNumber")
    public LoanEntity() {
    }

    /**
     * All-args constructor for loan entity creation.
     *
     * @param id the loan ID
     * @param borrowerId the borrower ID
     * @param groupId the group ID
     * @param principal the principal amount
     * @param interestRatePercent the interest rate percentage
     * @param cycleDays the cycle days
     * @param disbursementDate the disbursement date
     * @param endDate the end date
     * @param penaltyFlatFee the penalty flat fee
     * @param penaltyPercentage the penalty percentage
     * @param totalInterestDue the total interest due
     * @param totalPenaltiesDue the total penalties due
     * @param totalRepaid the total repaid
     * @param status the loan status
     */
    @SuppressWarnings("checkstyle:HiddenField")
    public LoanEntity(
        final UUID id,
        final UUID borrowerId,
        final UUID groupId,
        final BigDecimal principal,
        final BigDecimal interestRatePercent,
        final Integer cycleDays,
        final LocalDate disbursementDate,
        final LocalDate endDate,
        final BigDecimal penaltyFlatFee,
        final BigDecimal penaltyPercentage,
        final BigDecimal totalInterestDue,
        final BigDecimal totalPenaltiesDue,
        final BigDecimal totalRepaid,
        final String status
    ) {
        this.id = id;
        this.borrowerId = borrowerId;
        this.groupId = groupId;
        this.principal = principal;
        this.interestRatePercent = interestRatePercent;
        this.cycleDays = cycleDays;
        this.disbursementDate = disbursementDate;
        this.endDate = endDate;
        this.penaltyFlatFee = penaltyFlatFee;
        this.penaltyPercentage = penaltyPercentage;
        this.totalInterestDue = totalInterestDue;
        this.totalPenaltiesDue = totalPenaltiesDue;
        this.totalRepaid = totalRepaid;
        this.status = status;
    }

    /**
     * Converts this entity to a Loan domain aggregate.
     *
     * @return the Loan domain aggregate
     */
    public Loan toDomain() {
        return Loan.reconstitute(
            id,
            borrowerId,
            groupId,
            new LoanTerms(
                Money.of(principal),
                interestRatePercent,
                cycleDays,
                disbursementDate,
                endDate
            ),
            new PenaltyPolicy(Money.of(penaltyFlatFee), penaltyPercentage),
            Money.of(totalInterestDue),
            Money.of(totalPenaltiesDue),
            Money.of(totalRepaid),
            LoanStatus.valueOf(status)
        );
    }

    /**
     * Creates a LoanEntity from a Loan domain aggregate.
     *
     * @param loan the Loan domain aggregate
     * @return a new LoanEntity
     */
    public static LoanEntity fromDomain(final Loan loan) {
        return new LoanEntity(
            loan.getId(),
            loan.getBorrowerId(),
            loan.getGroupId(),
            loan.getTerms().getPrincipal().getAmount(),
            loan.getTerms().getInterestRatePercent(),
            loan.getTerms().getCycleDays(),
            loan.getTerms().getDisbursementDate(),
            loan.getTerms().getEndDate(),
            loan.getPenaltyPolicy().getFlatFeeAmount().getAmount(),
            loan.getPenaltyPolicy().getPercentageOfPrincipal(),
            loan.getTotalInterestDue().getAmount(),
            loan.getTotalPenaltiesDue().getAmount(),
            loan.getTotalRepaid().getAmount(),
            loan.getStatus().name()
        );
    }

    /**
     * Returns the loan's unique identifier.
     *
     * @return the loan ID
     */
    public UUID getId() {
        return id;
    }

    /**
     * Sets the loan's unique identifier.
     *
     * @param id the loan ID to set
     */
    @SuppressWarnings("checkstyle:HiddenField")
        // CHECKSTYLE.OFF: HiddenField
    public void setId(final UUID id) {
        // CHECKSTYLE.OFF: HiddenField
        this.id = id;
    }
        // CHECKSTYLE.ON: HiddenField
    // CHECKSTYLE.ON: HiddenField

    /**
     * Returns the borrower's identifier.
     *
     * @return the borrower ID
     */
    public UUID getBorrowerId() {
        return borrowerId;
    }

    /**
     * Sets the borrower's identifier.
     *
     * @param borrowerId the borrower ID to set
     */
    @SuppressWarnings("checkstyle:HiddenField")
        // CHECKSTYLE.OFF: HiddenField
    public void setBorrowerId(final UUID borrowerId) {
        // CHECKSTYLE.OFF: HiddenField
        this.borrowerId = borrowerId;
    }
        // CHECKSTYLE.ON: HiddenField
    // CHECKSTYLE.ON: HiddenField

    /**
     * Returns the group's identifier.
     *
     * @return the group ID
     */
    public UUID getGroupId() {
        return groupId;
    }

    /**
     * Sets the group's identifier.
     *
     * @param groupId the group ID to set
     */
    @SuppressWarnings("checkstyle:HiddenField")
        // CHECKSTYLE.OFF: HiddenField
    public void setGroupId(final UUID groupId) {
        // CHECKSTYLE.OFF: HiddenField
        this.groupId = groupId;
    }
        // CHECKSTYLE.ON: HiddenField
    // CHECKSTYLE.ON: HiddenField

    /**
     * Returns the principal amount.
     *
     * @return the principal amount
     */
    public BigDecimal getPrincipal() {
        return principal;
    }

    /**
     * Sets the principal amount.
     *
     * @param principal the principal amount to set
     */
    @SuppressWarnings("checkstyle:HiddenField")
        // CHECKSTYLE.OFF: HiddenField
    public void setPrincipal(final BigDecimal principal) {
        // CHECKSTYLE.OFF: HiddenField
        this.principal = principal;
    }
        // CHECKSTYLE.ON: HiddenField
    // CHECKSTYLE.ON: HiddenField

    /**
     * Returns the interest rate percentage.
     *
     * @return the interest rate percent
     */
    public BigDecimal getInterestRatePercent() {
        return interestRatePercent;
    }

    /**
     * Sets the interest rate percentage.
     *
     * @param interestRatePercent the interest rate percent to set
     */
    @SuppressWarnings("checkstyle:HiddenField")
        // CHECKSTYLE.OFF: HiddenField
    public void setInterestRatePercent(final BigDecimal interestRatePercent) {
        // CHECKSTYLE.OFF: HiddenField
        this.interestRatePercent = interestRatePercent;
    }
        // CHECKSTYLE.ON: HiddenField
    // CHECKSTYLE.ON: HiddenField

    /**
     * Returns the interest cycle days.
     *
     * @return the cycle days
     */
    public Integer getCycleDays() {
        return cycleDays;
    }

    /**
     * Sets the interest cycle days.
     *
     * @param cycleDays the cycle days to set
     */
    @SuppressWarnings("checkstyle:HiddenField")
        // CHECKSTYLE.OFF: HiddenField
    public void setCycleDays(final Integer cycleDays) {
        // CHECKSTYLE.OFF: HiddenField
        this.cycleDays = cycleDays;
    }
        // CHECKSTYLE.ON: HiddenField
    // CHECKSTYLE.ON: HiddenField

    /**
     * Returns the disbursement date.
     *
     * @return the disbursement date
     */
    public LocalDate getDisbursementDate() {
        return disbursementDate;
    }

    /**
     * Sets the disbursement date.
     *
     * @param disbursementDate the disbursement date to set
     */
    @SuppressWarnings("checkstyle:HiddenField")
        // CHECKSTYLE.OFF: HiddenField
    public void setDisbursementDate(final LocalDate disbursementDate) {
        // CHECKSTYLE.OFF: HiddenField
        this.disbursementDate = disbursementDate;
    }
        // CHECKSTYLE.ON: HiddenField
    // CHECKSTYLE.ON: HiddenField

    /**
     * Returns the loan end date.
     *
     * @return the end date
     */
    public LocalDate getEndDate() {
        return endDate;
    }

    /**
     * Sets the loan end date.
     *
     * @param endDate the end date to set
     */
    @SuppressWarnings("checkstyle:HiddenField")
        // CHECKSTYLE.OFF: HiddenField
    public void setEndDate(final LocalDate endDate) {
        // CHECKSTYLE.OFF: HiddenField
        this.endDate = endDate;
    }
        // CHECKSTYLE.ON: HiddenField
    // CHECKSTYLE.ON: HiddenField

    /**
     * Returns the penalty flat fee.
     *
     * @return the penalty flat fee
     */
    public BigDecimal getPenaltyFlatFee() {
        return penaltyFlatFee;
    }

    /**
     * Sets the penalty flat fee.
     *
     * @param penaltyFlatFee the penalty flat fee to set
     */
    @SuppressWarnings("checkstyle:HiddenField")
        // CHECKSTYLE.OFF: HiddenField
    public void setPenaltyFlatFee(final BigDecimal penaltyFlatFee) {
        // CHECKSTYLE.OFF: HiddenField
        this.penaltyFlatFee = penaltyFlatFee;
    }
        // CHECKSTYLE.ON: HiddenField
    // CHECKSTYLE.ON: HiddenField

    /**
     * Returns the penalty percentage.
     *
     * @return the penalty percentage
     */
    public BigDecimal getPenaltyPercentage() {
        return penaltyPercentage;
    }

    /**
     * Sets the penalty percentage.
     *
     * @param penaltyPercentage the penalty percentage to set
     */
    @SuppressWarnings("checkstyle:HiddenField")
        // CHECKSTYLE.OFF: HiddenField
    public void setPenaltyPercentage(final BigDecimal penaltyPercentage) {
        // CHECKSTYLE.OFF: HiddenField
        this.penaltyPercentage = penaltyPercentage;
    }
        // CHECKSTYLE.ON: HiddenField
    // CHECKSTYLE.ON: HiddenField

    /**
     * Returns the total interest due.
     *
     * @return the total interest due
     */
    public BigDecimal getTotalInterestDue() {
        return totalInterestDue;
    }

    /**
     * Sets the total interest due.
     *
     * @param totalInterestDue the total interest due to set
     */
    @SuppressWarnings("checkstyle:HiddenField")
        // CHECKSTYLE.OFF: HiddenField
    public void setTotalInterestDue(final BigDecimal totalInterestDue) {
        // CHECKSTYLE.OFF: HiddenField
        this.totalInterestDue = totalInterestDue;
    }
        // CHECKSTYLE.ON: HiddenField
    // CHECKSTYLE.ON: HiddenField

    /**
     * Returns the total penalties due.
     *
     * @return the total penalties due
     */
    public BigDecimal getTotalPenaltiesDue() {
        return totalPenaltiesDue;
    }

    /**
     * Sets the total penalties due.
     *
     * @param totalPenaltiesDue the total penalties due to set
     */
    @SuppressWarnings("checkstyle:HiddenField")
        // CHECKSTYLE.OFF: HiddenField
    public void setTotalPenaltiesDue(final BigDecimal totalPenaltiesDue) {
        // CHECKSTYLE.OFF: HiddenField
        this.totalPenaltiesDue = totalPenaltiesDue;
    }
        // CHECKSTYLE.ON: HiddenField
    // CHECKSTYLE.ON: HiddenField

    /**
     * Returns the total amount repaid.
     *
     * @return the total repaid
     */
    public BigDecimal getTotalRepaid() {
        return totalRepaid;
    }

    /**
     * Sets the total amount repaid.
     *
     * @param totalRepaid the total repaid to set
     */
    @SuppressWarnings("checkstyle:HiddenField")
        // CHECKSTYLE.OFF: HiddenField
    public void setTotalRepaid(final BigDecimal totalRepaid) {
        // CHECKSTYLE.OFF: HiddenField
        this.totalRepaid = totalRepaid;
    }
        // CHECKSTYLE.ON: HiddenField
    // CHECKSTYLE.ON: HiddenField

    /**
     * Returns the loan status.
     *
     * @return the status
     */
    public String getStatus() {
        return status;
    }

    /**
     * Sets the loan status.
     *
     * @param status the status to set
     */
    @SuppressWarnings("checkstyle:HiddenField")
        // CHECKSTYLE.OFF: HiddenField
    public void setStatus(final String status) {
        // CHECKSTYLE.OFF: HiddenField
        this.status = status;
    }
        // CHECKSTYLE.ON: HiddenField
    // CHECKSTYLE.ON: HiddenField
    // CHECKSTYLE.ON: HiddenField
}
