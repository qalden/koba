package tz.co.kobatrust.loan.domain.value;

/**
 * Enumeration of loan statuses.
 */
public enum LoanStatus {

    /** Loan is active. */
    ACTIVE("active"),

    /** Loan is overdue. */
    OVERDUE("overdue"),

    /** Loan is settled. */
    SETTLED("settled");

    /** The status code. */
    private final String code;

    /**
     * Constructs a LoanStatus with a code.
     *
     * @param code the status code
     */
    // CHECKSTYLE.OFF: HiddenField - Constructor parameters necessarily hide fields
    LoanStatus(final String code) {
        // CHECKSTYLE.ON: HiddenField
        this.code = code;
    }

    /**
     * Gets the status code.
     *
     * @return the status code
     */
    public String getCode() {
        return code;
    }

    /**
     * Converts a string code to a LoanStatus.
     *
     * @param code the status code
     * @return the corresponding LoanStatus
     * @throws IllegalArgumentException if code is unknown
     */
    public static LoanStatus fromCode(final String code) {
        for (LoanStatus status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException(
            "Unknown loan status code: " + code
        );
    }
}
