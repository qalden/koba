package tz.co.kobatrust.reconciliation.domain.event;

import java.time.LocalDateTime;
import java.util.UUID;
import tz.co.kobatrust.reconciliation.domain.value.ReconciliationStatus;

/**
 * Domain event: Reconciliation state transitioned.
 *
 * Emitted when reconciliation moves from one state to another.
 */
public final class ReconciliationStateTransitioned extends DomainEvent {

    private final UUID reconciliationId;
    private final UUID groupId;
    private final ReconciliationStatus fromStatus;
    private final ReconciliationStatus toStatus;
    private final String reason;
    private final LocalDateTime transitionedAt;

    public ReconciliationStateTransitioned(
        final UUID reconciliationId,
        final UUID groupId,
        final ReconciliationStatus fromStatus,
        final ReconciliationStatus toStatus,
        final String reason,
        final LocalDateTime transitionedAt
    ) {
        super(reconciliationId, "ReconciliationCycle");
        this.reconciliationId = reconciliationId;
        this.groupId = groupId;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.reason = reason;
        this.transitionedAt = transitionedAt;
    }

    public UUID getReconciliationId() {
        return reconciliationId;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public ReconciliationStatus getFromStatus() {
        return fromStatus;
    }

    public ReconciliationStatus getToStatus() {
        return toStatus;
    }

    public String getReason() {
        return reason;
    }

    public LocalDateTime getTransitionedAt() {
        return transitionedAt;
    }
}
