package tz.co.kobatrust.loan.domain.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Abstract base class for domain events.
 */
public abstract class DomainEvent {

    /** Event ID. */
    private final UUID id;

    /** Time when event occurred. */
    private final Instant occurredAt;

    /** Aggregate ID. */
    private final UUID aggregateId;

    /** Aggregate type. */
    private final String aggregateType;

    /**
     * Constructs a new DomainEvent.
     *
     * @param aggregateId the aggregate ID
     * @param aggregateType the aggregate type
     */
    // CHECKSTYLE.OFF: HiddenField
    protected DomainEvent(
        final UUID aggregateId,
        final String aggregateType
    ) {
        // CHECKSTYLE.ON: HiddenField
        this.id = UUID.randomUUID();
        this.occurredAt = Instant.now();
        this.aggregateId = aggregateId;
        this.aggregateType = aggregateType;
    }
    // CHECKSTYLE.ON: HiddenField

    /**
     * Gets the event ID.
     *
     * @return the event ID
     */
    public UUID getId() {
        return id;
    }

    /**
     * Gets the time when the event occurred.
     *
     * @return the occurred at time
     */
    public Instant getOccurredAt() {
        return occurredAt;
    }

    /**
     * Gets the event type.
     *
     * @return the event type
     */
    public abstract String getEventType();

    /**
     * Gets the aggregate ID.
     *
     * @return the aggregate ID
     */
    public UUID getAggregateId() {
        return aggregateId;
    }

    /**
     * Gets the aggregate type.
     *
     * @return the aggregate type
     */
    public String getAggregateType() {
        return aggregateType;
    }

    /**
     * Returns a string representation of this domain event.
     *
     * @return a string representation
     */
    @Override
    public String toString() {
        return getClass().getSimpleName()
            + "{id=" + id
            + ", occurredAt=" + occurredAt
            + ", aggregateId=" + aggregateId
            + ", aggregateType='" + aggregateType + '\''
            + '}';
    }
}

