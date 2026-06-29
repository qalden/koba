package tz.co.kobatrust.reconciliation.domain.event;

import java.time.Instant;
import java.util.UUID;

public abstract class DomainEvent {
    private final UUID id;
    private final Instant occurredAt;
    protected final UUID aggregateId;
    protected final String aggregateType;

    protected DomainEvent(UUID aggregateId, String aggregateType) {
        this.id = UUID.randomUUID();
        this.occurredAt = Instant.now();
        this.aggregateId = aggregateId;
        this.aggregateType = aggregateType;
    }

    public UUID getId() {
        return id;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getEventType() {
        return this.getClass().getSimpleName();
    }

    public UUID getAggregateId() {
        return aggregateId;
    }

    public String getAggregateType() {
        return aggregateType;
    }
}
