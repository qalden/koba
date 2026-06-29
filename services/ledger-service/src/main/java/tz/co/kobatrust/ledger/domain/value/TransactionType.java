package tz.co.kobatrust.ledger.domain.value;

public enum TransactionType {
    CONTRIBUTION("contribution"),
    LOAN_DISBURSEMENT("loan_disbursement"),
    LOAN_REPAYMENT("loan_repayment"),
    INTEREST_ACCRUAL("interest_accrual"),
    PENALTY_ASSESSMENT("penalty_assessment");

    private final String code;

    TransactionType(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
