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
public class Loan {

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
    private LoanStatus status;

    /** Domain events. */
    private final List<DomainEvent> domainEvents;

    private Loan(
        UUID id,
        UUID borrowerId,
        UUID groupId,
        LoanTerms terms,
        PenaltyPolicy penaltyPolicy,
        Money totalInterestDue,
        Money totalPenaltiesDue,
        Money totalRepaid,
        LoanStatus status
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

    public static Loan createWithTerms(
        UUID borrowerId,
        UUID groupId,
        LoanTerms terms,
        PenaltyPolicy penaltyPolicy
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
        loan.recordEvent(new LoanCreated(loan.id, loan.borrowerId, loan.groupId, loan.terms));
        return loan;
    }

    public static Loan reconstitute(
        UUID id,
        UUID borrowerId,
        UUID groupId,
        LoanTerms terms,
        PenaltyPolicy penaltyPolicy,
        Money totalInterestDue,
        Money totalPenaltiesDue,
        Money totalRepaid,
        LoanStatus status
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

    public void accrueInterestForCycle(int cycle) {
        if (status == LoanStatus.SETTLED) {
            throw new IllegalStateException("Cannot accrue interest on settled loan");
        }
        Money cycleInterest = terms.calculateMonthlyInterest();
        totalInterestDue = totalInterestDue.add(cycleInterest);
        recordEvent(new InterestAccrued(id, borrowerId, cycleInterest, cycle));
    }

    public void markOverdue(LocalDate asOf) {
        if (status == LoanStatus.SETTLED) {
            throw new IllegalStateException("Cannot mark settled loan as overdue");
        }
        if (status == LoanStatus.OVERDUE) {
            return;
        }
        LoanStatus oldStatus = status;
        this.status = LoanStatus.OVERDUE;

        int daysOverdue = terms.daysOverdue(asOf);
        if (daysOverdue > 0) {
            Money penalties = penaltyPolicy.calculatePenalty(terms.getPrincipal(), daysOverdue, terms.getCycleDays());
            totalPenaltiesDue = totalPenaltiesDue.add(penalties);
        }

        recordEvent(new LoanStatusChanged(id, borrowerId, oldStatus, status, asOf));
    }

    public void recordRepayment(Money amount) {
        if (status == LoanStatus.SETTLED) {
            throw new IllegalStateException("Cannot record repayment on settled loan");
        }
        if (amount == null || amount.isNegative()) {
            throw new IllegalArgumentException("Repayment amount must be positive");
        }
        totalRepaid = totalRepaid.add(amount);
        recordEvent(new LoanRepaid(id, borrowerId, amount));
    }

    public void settle(LocalDate asOf) {
        if (status == LoanStatus.SETTLED) {
            return;
        }
        LoanStatus oldStatus = status;
        this.status = LoanStatus.SETTLED;
        recordEvent(new LoanSettled(id, borrowerId, asOf));
    }

    public Money getOutstandingBalance() {
        Money outstanding = terms.getPrincipal().subtract(totalRepaid);
        return outstanding.isNegative() ? Money.of(BigDecimal.ZERO) : outstanding;
    }

    public Money getTotalDue() {
        return getOutstandingBalance().add(totalInterestDue).add(totalPenaltiesDue);
    }

    public int getDaysOverdue(LocalDate asOf) {
        return terms.daysOverdue(asOf);
    }

    public UUID getId() {
        return id;
    }

    public UUID getBorrowerId() {
        return borrowerId;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public LoanTerms getTerms() {
        return terms;
    }

    public PenaltyPolicy getPenaltyPolicy() {
        return penaltyPolicy;
    }

    public Money getTotalInterestDue() {
        return totalInterestDue;
    }

    public Money getTotalPenaltiesDue() {
        return totalPenaltiesDue;
    }

    public Money getTotalRepaid() {
        return totalRepaid;
    }

    public LoanStatus getStatus() {
        return status;
    }

    public List<DomainEvent> getDomainEvents() {
        return new ArrayList<>(domainEvents);
    }

    private void recordEvent(DomainEvent event) {
        domainEvents.add(event);
    }
}
