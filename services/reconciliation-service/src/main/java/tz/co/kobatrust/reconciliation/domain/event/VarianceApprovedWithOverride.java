package tz.co.kobatrust.reconciliation.domain.event;

import java.util.UUID;

/** Event emitted when variance is approved with an administrative override. */
public final class VarianceApprovedWithOverride extends DomainEvent {
    private final UUID groupId;
    private final String reason;

    /**
     * Constructs a VarianceApprovedWithOverride event.
     *
     * @param aggregateId the reconciliation cycle ID
     * @param groupIdParam the group ID
     * @param reasonParam the override reason
     */
    public VarianceApprovedWithOverride(
        final UUID aggregateId,
        final UUID groupIdParam,
        final String reasonParam
    ) {
        super(aggregateId, "ReconciliationCycle");
        this.groupId = groupIdParam;
        this.reason = reasonParam;
    }

    /**
     * Gets the group ID.
     *
     * @return the group ID
     */
    public UUID getGroupId() {
        return groupId;
    }

    /**
     * Gets the override reason.
     *
     * @return the override reason
     */
    public String getReason() {
        return reason;
    }
}
