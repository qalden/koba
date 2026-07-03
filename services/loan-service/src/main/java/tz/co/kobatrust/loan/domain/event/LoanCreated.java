package tz.co.kobatrust.loan.domain.event;

import java.util.UUID;
import tz.co.kobatrust.loan.domain.value.LoanTerms;

/**
 * Domain event for when a loan is created.
 */
public final class LoanCreated extends DomainEvent {

    /** Loan ID. */
    private final UUID loanId;

    /** Borrower ID. */
    private final UUID borrowerId;

    /** Group ID. */
    private final UUID groupId;

    /** Loan terms. */
    private final LoanTerms terms;

    /**
     * Constructs a new LoanCreated event.
     *
     * @param loanId the loan ID
     * @param borrowerId the borrower ID
     * @param groupId the group ID
     * @param terms the loan terms
     */
    @SuppressWarnings("checkstyle:HiddenField")
    // CHECKSTYLE.OFF: HiddenField
    public LoanCreated(
            final UUID loanId,
            final UUID borrowerId,
            final UUID groupId,
            final LoanTerms terms) {
            // CHECKSTYLE.ON: HiddenField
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
     * Gets the group ID.
     *
     * @return the group ID
     */
    public UUID getGroupId() {
        return groupId;
    }

    /**
     * Gets the loan terms.
     *
     * @return the terms
     */
    public LoanTerms getTerms() {
        return terms;
    }
}

