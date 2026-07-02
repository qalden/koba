package tz.co.kobatrust.loan.domain.event;

import java.time.LocalDate;
import java.util.UUID;

public final class LoanSettled extends DomainEvent {

    private final UUID loanId;
    private final UUID borrowerId;
    private final LocalDate settledAt;

    public LoanSettled(UUID loanId, UUID borrowerId, LocalDate settledAt) {
        super(loanId, "Loan");
        this.loanId = loanId;
        this.borrowerId = borrowerId;
        this.settledAt = settledAt;
    }

    @Override
    public String getEventType() {
        return "LoanSettled";
    }

    public UUID getLoanId() {
        return loanId;
    }

    public UUID getBorrowerId() {
        return borrowerId;
    }

    public LocalDate getSettledAt() {
        return settledAt;
    }
}
