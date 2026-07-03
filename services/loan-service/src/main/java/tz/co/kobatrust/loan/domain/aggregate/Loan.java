package tz.co.kobatrust.loan.domain.aggregate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import tz.co.kobatrust.loan.domain.event.DomainEvent;
import tz.co.kobatrust.loan.domain.event.InterestAccrued;
import tz.co.kobatrust.loan.domain.event.LoanCreated;
import tz.co.kobatrust.loan.domain.event.LoanRepaid;
import tz.co.kobatrust.loan.domain.event.LoanSettled;
import tz.co.kobatrust.loan.domain.event.LoanStatusChanged;
import tz.co.kobatrust.loan.domain.value.LoanStatus;
import tz.co.kobatrust.loan.domain.value.LoanTerms;
import tz.co.kobatrust.loan.domain.value.Money;
import tz.co.kobatrust.loan.domain.value.PenaltyPolicy;

/**
 * Loan aggregate root entity.
 */
public final class Loan {

    /** Loan ID. */
    private final UUID id;

    /** Borrower ID. */
    private final UUID borrowerId;

    /** Group ID. */
    private final UUID groupId;

    /** Loan terms. */
    private final LoanTerms terms;

    /** Penalty policy. */
    private final PenaltyPolicy penaltyPolicy;

    /** Total interest due. */
    private Money totalInterestDue;

    /** Total penalties due. */
    private Money totalPenaltiesDue;

    /** Total repaid. */
    private Money totalRepaid;

    /** Loan status. */
        @SuppressWarnings("checkstyle:ParameterNumber")
    private LoanStatus status;

    /** Domain events. */
    private final List<DomainEvent> domainEvents;

    /**
     * Private constructor for Loan.
     *
     * @param id the loan ID
     * @param borrowerId the borrower ID
     * @param groupId the group ID
     * @param terms the loan terms
     * @param penaltyPolicy the penalty policy
     * @param totalInterestDue the total interest due
     * @param totalPenaltiesDue the total penalties due
     * @param totalRepaid the total repaid amount
     * @param status the loan status
     */
    // CHECKSTYLE.OFF: HiddenField,ParameterNumber
        @SuppressWarnings("checkstyle:ParameterNumber")
    private Loan(
        final UUID id,
        final UUID borrowerId,
        final UUID groupId,
        final LoanTerms terms,
        final PenaltyPolicy penaltyPolicy,
        final Money totalInterestDue,
        final Money totalPenaltiesDue,
        final Money totalRepaid,
        final LoanStatus status
    ) {
            this.id = id;
        this.borrowerId = borrowerId;
        this.groupId = groupId;
        this.terms = terms;
        this.penaltyPolicy = penaltyPolicy;
        this.totalInterestDue = totalInterestDue;
        this.totalPenaltiesDue = totalPenaltiesDue;
        this.totalRepaid = totalRepaid;
        this.status = status;
        this.domainEvents = new ArrayList<>();
    }
    // CHECKSTYLE.ON: HiddenField

    /**
     * Factory method to create a new loan with terms.
     *
     * @param borrowerId the borrower ID
     * @param groupId the group ID
     * @param terms the loan terms
     * @param penaltyPolicy the penalty policy
     * @return a new Loan instance
     */
    public static Loan createWithTerms(
        final UUID borrowerId,
        final UUID groupId,
        final LoanTerms terms,
        final PenaltyPolicy penaltyPolicy
    ) {
        Loan loan = new Loan(
            UUID.randomUUID(),
            borrowerId,
            groupId,
            terms,
            penaltyPolicy,
            Money.of(BigDecimal.ZERO),
            Money.of(BigDecimal.ZERO),
            Money.of(BigDecimal.ZERO),
            LoanStatus.ACTIVE
        );
        loan.recordEvent(
            new LoanCreated(
                loan.id,
                loan.borrowerId,
                loan.groupId,
                loan.terms
            )
        );
        return loan;
    }

    /**
     * Factory method to reconstitute a Loan from stored state.
     *
     * @param id the loan ID
     * @param borrowerId the borrower ID
     * @param groupId the group ID
     * @param terms the loan terms
     * @param penaltyPolicy the penalty policy
     * @param totalInterestDue the total interest due
     * @param totalPenaltiesDue the total penalties due
     * @param totalRepaid the total repaid amount
     * @param status the loan status
     * @return a reconstituted Loan instance
     */
    // CHECKSTYLE.OFF: ParameterNumber - Aggregate reconstitution requires all state
        @SuppressWarnings("checkstyle:ParameterNumber")
    public static Loan reconstitute(
        final UUID id,
        final UUID borrowerId,
        final UUID groupId,
        final LoanTerms terms,
        final PenaltyPolicy penaltyPolicy,
        final Money totalInterestDue,
        final Money totalPenaltiesDue,
        final Money totalRepaid,
        final LoanStatus status
    ) {
        return new Loan(
            id,
            borrowerId,
            groupId,
            terms,
            penaltyPolicy,
            totalInterestDue,
            totalPenaltiesDue,
            totalRepaid,
            status
        );
    }
    // CHECKSTYLE.ON: ParameterNumber

    /**
     * Accrues interest for a specific cycle on this loan.
     *
     * @param cycle the interest cycle number
     * @throws IllegalStateException if the loan is settled
     */
    public void accrueInterestForCycle(final int cycle) {
        if (status == LoanStatus.SETTLED) {
            throw new IllegalStateException(
                "Cannot accrue interest on settled loan"
            );
        }
        Money cycleInterest = terms.calculateMonthlyInterest();
        totalInterestDue = totalInterestDue.add(cycleInterest);
        recordEvent(
            new InterestAccrued(
                id,
                borrowerId,
                cycleInterest,
                cycle
            )
        );
    }

    /**
     * Marks this loan as overdue as of a specific date.
     *
     * @param asOf the date to check overdue status
     * @throws IllegalStateException if the loan is already settled
     */
    public void markOverdue(final LocalDate asOf) {
        if (status == LoanStatus.SETTLED) {
            throw new IllegalStateException(
                "Cannot mark settled loan as overdue"
            );
        }
        if (status == LoanStatus.OVERDUE) {
            return;
        }
        LoanStatus oldStatus = status;
        this.status = LoanStatus.OVERDUE;

        int daysOverdue = terms.daysOverdue(asOf);
        if (daysOverdue > 0) {
            Money penalties = penaltyPolicy.calculatePenalty(
                terms.getPrincipal(),
                daysOverdue,
                terms.getCycleDays()
            );
            totalPenaltiesDue = totalPenaltiesDue.add(penalties);
        }

        recordEvent(
            new LoanStatusChanged(
                id,
                borrowerId,
                oldStatus,
                status,
                asOf
            )
        );
    }

    /**
     * Records a repayment on this loan.
     *
     * @param amount the repayment amount
     * @throws IllegalStateException if the loan is already settled
     * @throws IllegalArgumentException if amount is null or negative
     */
    public void recordRepayment(final Money amount) {
        if (status == LoanStatus.SETTLED) {
            throw new IllegalStateException(
                "Cannot record repayment on settled loan"
            );
        }
        if (amount == null || amount.isNegative()) {
            throw new IllegalArgumentException(
                "Repayment amount must be positive"
            );
        }
        totalRepaid = totalRepaid.add(amount);
        recordEvent(new LoanRepaid(id, borrowerId, amount));
    }

    /**
     * Settles this loan as of a specific date.
     *
     * @param asOf the date the loan is settled
     */
        // CHECKSTYLE.OFF: HiddenField
    public void settle(final LocalDate asOf) {
        if (status == LoanStatus.SETTLED) {
            return;
        }
        LoanStatus oldStatus = status;
        this.status = LoanStatus.SETTLED;
        recordEvent(new LoanSettled(id, borrowerId, asOf));
    }
    // CHECKSTYLE.ON: HiddenField

    /**
     * Gets the outstanding balance (principal minus repaid).
     *
     * @return the outstanding balance
     */
    public Money getOutstandingBalance() {
        Money outstanding = terms.getPrincipal().subtract(totalRepaid);
        return outstanding.isNegative()
            ? Money.of(BigDecimal.ZERO)
            : outstanding;
    }

    /**
     * Gets the total amount due (outstanding + interest + penalties).
     *
     * @return the total due
     */
    public Money getTotalDue() {
        return getOutstandingBalance()
            .add(totalInterestDue)
            .add(totalPenaltiesDue);
    }

    /**
     * Gets the number of days this loan is overdue.
     *
     * @param asOf the date to check overdue status
     * @return the number of days overdue
     */
    public int getDaysOverdue(final LocalDate asOf) {
        return terms.daysOverdue(asOf);
    }

    /**
     * Gets the loan ID.
     *
     * @return the loan ID
     */
    public UUID getId() {
        return id;
    }

    /**
     * Gets the borrower ID.
     *
     * @return the borrower ID
     */
    public UUID getBorrowerId() {
        return borrowerId;
    }

    /**
     * Gets the group ID.
     *
     * @return the group ID
     */
    public UUID getGroupId() {
        return groupId;
    }

    /**
     * Gets the loan terms.
     *
     * @return the loan terms
     */
    public LoanTerms getTerms() {
        return terms;
    }

    /**
     * Gets the penalty policy.
     *
     * @return the penalty policy
     */
    public PenaltyPolicy getPenaltyPolicy() {
        return penaltyPolicy;
    }

    /**
     * Gets the total interest due.
     *
     * @return the total interest due
     */
    public Money getTotalInterestDue() {
        return totalInterestDue;
    }

    /**
     * Gets the total penalties due.
     *
     * @return the total penalties due
     */
    public Money getTotalPenaltiesDue() {
        return totalPenaltiesDue;
    }

    /**
     * Gets the total amount repaid.
     *
     * @return the total repaid
     */
    public Money getTotalRepaid() {
        return totalRepaid;
    }

    /**
     * Gets the current loan status.
     *
     * @return the loan status
     */
    public LoanStatus getStatus() {
        return status;
    }

    /**
     * Gets a copy of all domain events recorded for this loan.
     *
     * @return a list of domain events
     */
    public List<DomainEvent> getDomainEvents() {
        return new ArrayList<>(domainEvents);
    }

    /**
     * Records a domain event on this loan.
     *
     * @param event the domain event to record
     */
    private void recordEvent(final DomainEvent event) {
        domainEvents.add(event);
    }
}
