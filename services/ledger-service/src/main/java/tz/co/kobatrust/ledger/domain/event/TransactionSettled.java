package tz.co.kobatrust.ledger.domain.event;

import java.util.UUID;
import tz.co.kobatrust.ledger.domain.value.Money;

/**
 * Domain event emitted when a transaction is settled (payment confirmed).
 * Transitions transaction status from RECORDED to SETTLED.
 */
public final class TransactionSettled extends DomainEvent {

    private final UUID transactionId;
    private final UUID groupId;
    private final Money amount;

    public TransactionSettled(UUID transactionId, UUID groupId, Money amount) {
        super(transactionId, "Transaction");
        this.transactionId = transactionId;
        this.groupId = groupId;
        this.amount = amount;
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
}
