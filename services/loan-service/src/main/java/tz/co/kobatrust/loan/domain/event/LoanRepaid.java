package tz.co.kobatrust.loan.domain.event;

import java.util.UUID;
import tz.co.kobatrust.loan.domain.value.Money;

/**
 * Domain event for when a loan is repaid.
 */
public final class LoanRepaid extends DomainEvent {

    /** Loan ID. */
    private final UUID loanId;

    /** Borrower ID. */
    private final UUID borrowerId;

    /** Repaid amount. */
    private final Money amount;

    /**
     * Constructs a new LoanRepaid event.
     *
     * @param loanId the loan ID
     * @param borrowerId the borrower ID
     * @param amount the repaid amount
     */
    @SuppressWarnings("checkstyle:HiddenField")
    // CHECKSTYLE.OFF: HiddenField
    public LoanRepaid(
            final UUID loanId,
            final UUID borrowerId,
            final Money amount) {
            // CHECKSTYLE.ON: HiddenField
        super(loanId, "Loan");
        this.loanId = loanId;
        this.borrowerId = borrowerId;
        this.amount = amount;
    }

    @Override
    public String getEventType() {
        return "LoanRepaid";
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
     * Gets the repaid amount.
     *
     * @return the amount
     */
    public Money getAmount() {
        return amount;
    }
}

