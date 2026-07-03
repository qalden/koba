package tz.co.kobatrust.ledger.domain.event;

import java.util.UUID;
import tz.co.kobatrust.ledger.domain.value.Money;

/**
 * Domain event emitted when a transaction is reversed (e.g., error correction, refund).
 * Reversal must be reconciled against original transaction.
 */
public final class TransactionReversed extends DomainEvent {

    private final UUID transactionId;
    private final UUID groupId;
    private final Money amount;
    private final String reason;

    public TransactionReversed(UUID transactionId, UUID groupId, Money amount, String reason) {
        super(transactionId, "Transaction");
        this.transactionId = transactionId;
        this.groupId = groupId;
        this.amount = amount;
        this.reason = reason;
    }

    public UUID getTransactionId() {
        return transactionId;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public Money getAmount() {
        return amount;
    }

    public String getReason() {
        return reason;
    }
}
