package tz.co.kobatrust.loan.domain.event;

import java.util.UUID;
import tz.co.kobatrust.loan.domain.value.Money;

public final class LoanRepaid extends DomainEvent {

    private final UUID loanId;
    private final UUID borrowerId;
    private final Money amount;

    public LoanRepaid(UUID loanId, UUID borrowerId, Money amount) {
        super(loanId, "Loan");
        this.loanId = loanId;
        this.borrowerId = borrowerId;
        this.amount = amount;
    }

    @Override
    public String getEventType() {
        return "LoanRepaid";
    }

    public UUID getLoanId() {
        return loanId;
    }

    public UUID getBorrowerId() {
        return borrowerId;
    }

    public Money getAmount() {
        return amount;
    }
}
