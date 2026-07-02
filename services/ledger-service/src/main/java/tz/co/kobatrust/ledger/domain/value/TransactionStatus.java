package tz.co.kobatrust.ledger.domain.value;

public enum TransactionStatus {
    RECORDED("recorded"),
    SETTLED("settled"),
    REVERSED("reversed");

    private final String code;

    TransactionStatus(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
