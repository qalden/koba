package tz.co.kobatrust.reconciliation.domain.event;

import java.util.UUID;

public class VarianceResolved extends DomainEvent {
    private final UUID groupId;
    private final String resolutionNotes;

    public VarianceResolved(UUID aggregateId, UUID groupId, String resolutionNotes) {
        super(aggregateId, "ReconciliationCycle");
        this.groupId = groupId;
        this.resolutionNotes = resolutionNotes;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public String getResolutionNotes() {
        return resolutionNotes;
    }
}
