package tz.co.kobatrust.loan.domain.event;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Domain event for when a loan is settled.
 */
public final class LoanSettled extends DomainEvent {

    /** Loan ID. */
    private final UUID loanId;

    /** Borrower ID. */
    private final UUID borrowerId;

    /** Settlement date. */
    private final LocalDate settledAt;

    /**
     * Constructs a new LoanSettled event.
     *
     * @param loanId the loan ID
     * @param borrowerId the borrower ID
     * @param settledAt the settlement date
     */
    @SuppressWarnings("checkstyle:HiddenField")
    // CHECKSTYLE.OFF: HiddenField
    public LoanSettled(
            final UUID loanId,
            final UUID borrowerId,
            final LocalDate settledAt) {
            // CHECKSTYLE.ON: HiddenField
        super(loanId, "Loan");
        this.loanId = loanId;
        this.borrowerId = borrowerId;
        this.settledAt = settledAt;
    }

    @Override
    public String getEventType() {
        return "LoanSettled";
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
     * Gets the settlement date.
     *
     * @return the settled at date
     */
    public LocalDate getSettledAt() {
        return settledAt;
    }
}

