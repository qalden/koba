package tz.co.kobatrust.loan.domain.value;

/**
 * Enumeration of loan statuses.
 */
public enum LoanStatus {

    /** Loan is active. */
    ACTIVE("active"),
    OVERDUE("overdue"),
    SETTLED("settled");

    private final String code;

    LoanStatus(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static LoanStatus fromCode(String code) {
        for (LoanStatus status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown loan status code: " + code);
    }
}
