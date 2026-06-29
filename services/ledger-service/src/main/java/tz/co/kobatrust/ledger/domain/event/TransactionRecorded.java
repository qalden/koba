package tz.co.kobatrust.ledger.domain.event;

import java.util.UUID;
import tz.co.kobatrust.ledger.domain.value.Money;
import tz.co.kobatrust.ledger.domain.value.TransactionType;

public final class TransactionRecorded extends DomainEvent {

    private final UUID transactionId;
    private final UUID memberId;
    private final UUID groupId;
    private final Money amount;
    private final TransactionType type;

    public TransactionRecorded(
        UUID transactionId,
        UUID memberId,
        UUID groupId,
        Money amount,
        TransactionType type
    ) {
        super(transactionId, "Transaction");
        this.transactionId = transactionId;
        this.memberId = memberId;
        this.groupId = groupId;
        this.amount = amount;
        this.type = type;
    }

    public UUID getTransactionId() {
        return transactionId;
    }

    public UUID getMemberId() {
        return memberId;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public Money getAmount() {
        return amount;
    }

    public TransactionType getType() {
        return type;
    }
}
