package tz.co.kobatrust.loan.domain.event;

import java.util.UUID;
import tz.co.kobatrust.loan.domain.value.LoanTerms;

public final class LoanCreated extends DomainEvent {

    private final UUID loanId;
    private final UUID borrowerId;
    private final UUID groupId;
    private final LoanTerms terms;

    public LoanCreated(UUID loanId, UUID borrowerId, UUID groupId, LoanTerms terms) {
        super(loanId, "Loan");
        this.loanId = loanId;
        this.borrowerId = borrowerId;
        this.groupId = groupId;
        this.terms = terms;
    }

    @Override
    public String getEventType() {
        return "LoanCreated";
    }

    public UUID getLoanId() {
        return loanId;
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
}
