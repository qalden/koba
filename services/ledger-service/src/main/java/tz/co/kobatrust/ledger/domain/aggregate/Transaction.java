package tz.co.kobatrust.ledger.domain.aggregate;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import tz.co.kobatrust.ledger.domain.event.DomainEvent;
import tz.co.kobatrust.ledger.domain.event.TransactionRecorded;
import tz.co.kobatrust.ledger.domain.value.Money;
import tz.co.kobatrust.ledger.domain.value.TransactionStatus;
import tz.co.kobatrust.ledger.domain.value.TransactionType;

public class Transaction {

    private final UUID id;
    private final UUID memberId;
    private final UUID groupId;
    private final Money amount;
    private final TransactionType type;
    private final TransactionStatus status;
    private final LocalDate recordedDate;
    private final List<DomainEvent> domainEvents;

    private Transaction(
        UUID id,
        UUID memberId,
        UUID groupId,
        Money amount,
        TransactionType type,
        TransactionStatus status,
        LocalDate recordedDate
    ) {
        this.id = id;
        this.memberId = memberId;
        this.groupId = groupId;
        this.amount = amount;
        this.type = type;
        this.status = status;
        this.recordedDate = recordedDate;
        this.domainEvents = new ArrayList<>();
    }

    public static Transaction record(
        UUID memberId,
        UUID groupId,
        Money amount,
        TransactionType type
    ) {
        if (amount == null || amount.isNegative()) {
            throw new IllegalArgumentException("Transaction amount must be positive");
        }
        Transaction transaction = new Transaction(
            UUID.randomUUID(),
            memberId,
            groupId,
            amount,
            type,
            TransactionStatus.COMPLETED,
            LocalDate.now()
        );
        transaction.recordEvent(new TransactionRecorded(
            transaction.id,
            transaction.memberId,
            transaction.groupId,
            transaction.amount,
            transaction.type
        ));
        return transaction;
    }

    public static Transaction reconstitute(
        UUID id,
        UUID memberId,
        UUID groupId,
        Money amount,
        TransactionType type,
        TransactionStatus status,
        LocalDate recordedDate
    ) {
        return new Transaction(id, memberId, groupId, amount, type, status, recordedDate);
    }

    public UUID getId() {
        return id;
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

    public TransactionStatus getStatus() {
        return status;
    }

    public LocalDate getRecordedDate() {
        return recordedDate;
    }

    public List<DomainEvent> getDomainEvents() {
        return new ArrayList<>(domainEvents);
    }

    private void recordEvent(DomainEvent event) {
        domainEvents.add(event);
    }
}
