package tz.co.kobatrust.reconciliation.domain.event;

import java.util.UUID;

public class VarianceApprovedWithOverride extends DomainEvent {
    private final UUID groupId;
    private final String reason;

    public VarianceApprovedWithOverride(UUID aggregateId, UUID groupId, String reason) {
        super(aggregateId, "ReconciliationCycle");
        this.groupId = groupId;
        this.reason = reason;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public String getReason() {
        return reason;
    }
}
