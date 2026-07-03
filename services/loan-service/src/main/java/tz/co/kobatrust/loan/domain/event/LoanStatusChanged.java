package tz.co.kobatrust.loan.domain.event;

import java.time.LocalDate;
import java.util.UUID;
import tz.co.kobatrust.loan.domain.value.LoanStatus;

/**
 * Domain event for when a loan status changes.
 */
public final class LoanStatusChanged extends DomainEvent {

    /** Loan ID. */
    private final UUID loanId;

    /** Borrower ID. */
    private final UUID borrowerId;

    /** Old status. */
    private final LoanStatus oldStatus;

    /** New status. */
    private final LoanStatus newStatus;

    /** Change date. */
    private final LocalDate changedAt;

    /**
     * Constructs a new LoanStatusChanged event.
     *
     * @param loanId the loan ID
     * @param borrowerId the borrower ID
     * @param oldStatus the old loan status
     * @param newStatus the new loan status
     * @param changedAt the change date
     */
    @SuppressWarnings("checkstyle:HiddenField")
    // CHECKSTYLE.OFF: HiddenField
    public LoanStatusChanged(
            final UUID loanId,
            final UUID borrowerId,
            final LoanStatus oldStatus,
            final LoanStatus newStatus,
            final LocalDate changedAt) {
            // CHECKSTYLE.ON: HiddenField
        super(loanId, "Loan");
        this.loanId = loanId;
        this.borrowerId = borrowerId;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.changedAt = changedAt;
    }

    @Override
    public String getEventType() {
        return "LoanStatusChanged";
    }

    /**
     * Gets the loan ID.
     *
     * @return the loan ID
     */
    public UUID getLoanId() {
        return loanId;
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
     * Gets the old status.
     *
     * @return the old status
     */
    public LoanStatus getOldStatus() {
        return oldStatus;
    }

    /**
     * Gets the new status.
     *
     * @return the new status
     */
    public LoanStatus getNewStatus() {
        return newStatus;
    }

    /**
     * Gets the change date.
     *
     * @return the changed at date
     */
    public LocalDate getChangedAt() {
        return changedAt;
    }
}

