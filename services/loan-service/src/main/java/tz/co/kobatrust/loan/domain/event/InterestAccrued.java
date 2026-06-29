package tz.co.kobatrust.loan.domain.event;

import java.util.UUID;
import tz.co.kobatrust.loan.domain.value.Money;

public final class InterestAccrued extends DomainEvent {

    private final UUID loanId;
    private final UUID borrowerId;
    private final Money amount;
    private final int cycle;

    public InterestAccrued(UUID loanId, UUID borrowerId, Money amount, int cycle) {
        super(loanId, "Loan");
        this.loanId = loanId;
        this.borrowerId = borrowerId;
        this.amount = amount;
        this.cycle = cycle;
    }

    @Override
    public String getEventType() {
        return "InterestAccrued";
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

    public int getCycle() {
        return cycle;
    }
}
