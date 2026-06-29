package tz.co.kobatrust.reconciliation.domain.event;

import java.util.UUID;

public class NegativePoolOverrideUsed extends DomainEvent {
    private final UUID groupId;
    private final UUID overrideId;
    private final UUID memberId;

    public NegativePoolOverrideUsed(UUID aggregateId, UUID groupId, UUID overrideId, UUID memberId) {
        super(aggregateId, "ApprovedOverride");
        this.groupId = groupId;
        this.overrideId = overrideId;
        this.memberId = memberId;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public UUID getOverrideId() {
        return overrideId;
    }

    public UUID getMemberId() {
        return memberId;
    }
}
