package tz.co.kobatrust.loan.domain.event;

import java.util.UUID;
import tz.co.kobatrust.loan.domain.value.Money;

/**
 * Domain event for when interest is accrued on a loan.
 */
public final class InterestAccrued extends DomainEvent {

    /** Loan ID. */
    private final UUID loanId;

    /** Borrower ID. */
    private final UUID borrowerId;

    /** Accrued amount. */
    private final Money amount;

    /** Interest cycle. */
    private final int cycle;

    /**
     * Constructs a new InterestAccrued event.
     *
     * @param loanId the loan ID
     * @param borrowerId the borrower ID
     * @param amount the accrued amount
     * @param cycle the interest cycle
     */
    @SuppressWarnings("checkstyle:HiddenField")
    public InterestAccrued(
            // CHECKSTYLE.OFF: HiddenField
            final UUID loanId,
            final UUID borrowerId,
            final Money amount,
            // CHECKSTYLE.ON: HiddenField
            final int cycle) {
            super(loanId, "Loan");
        this.loanId = loanId;
        this.borrowerId = borrowerId;
        this.amount = amount;
        this.cycle = cycle;
    }
    // CHECKSTYLE.ON: HiddenField

    @Override
    public String getEventType() {
        return "InterestAccrued";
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
     * Gets the accrued amount.
     *
     * @return the amount
     */
    public Money getAmount() {
        return amount;
    }

    /**
     * Gets the interest cycle.
     *
     * @return the cycle
     */
    public int getCycle() {
        return cycle;
    }
}

