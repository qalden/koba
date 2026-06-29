package tz.co.kobatrust.ledger.domain.value;

public enum TransactionStatus {
    PENDING("pending"),
    COMPLETED("completed");

    private final String code;

    TransactionStatus(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
