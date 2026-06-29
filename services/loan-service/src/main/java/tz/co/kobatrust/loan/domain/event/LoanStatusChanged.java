package tz.co.kobatrust.loan.domain.event;

import java.time.LocalDate;
import java.util.UUID;
import tz.co.kobatrust.loan.domain.value.LoanStatus;

public final class LoanStatusChanged extends DomainEvent {

    private final UUID loanId;
    private final UUID borrowerId;
    private final LoanStatus oldStatus;
    private final LoanStatus newStatus;
    private final LocalDate changedAt;

    public LoanStatusChanged(
        UUID loanId,
        UUID borrowerId,
        LoanStatus oldStatus,
        LoanStatus newStatus,
        LocalDate changedAt
    ) {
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

    public UUID getLoanId() {
        return loanId;
    }

    public UUID getBorrowerId() {
        return borrowerId;
    }

    public LoanStatus getOldStatus() {
        return oldStatus;
    }

    public LoanStatus getNewStatus() {
        return newStatus;
    }

    public LocalDate getChangedAt() {
        return changedAt;
    }
}
