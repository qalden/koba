package tz.co.kobatrust.reconciliation.domain.event;

import java.util.UUID;

/** Event emitted when a negative pool override is used for a disbursement. */
public final class NegativePoolOverrideUsed extends DomainEvent {
    private final UUID groupId;
    private final UUID overrideId;
    private final UUID memberId;

    /**
     * Constructs a NegativePoolOverrideUsed event.
     *
     * @param aggregateId the override aggregate ID
     * @param groupIdParam the group ID
     * @param overrideIdParam the override ID
     * @param memberIdParam the member ID
     */
    public NegativePoolOverrideUsed(
        final UUID aggregateId,
        final UUID groupIdParam,
        final UUID overrideIdParam,
        final UUID memberIdParam
    ) {
        super(aggregateId, "ApprovedOverride");
        this.groupId = groupIdParam;
        this.overrideId = overrideIdParam;
        this.memberId = memberIdParam;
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
     * Gets the override ID.
     *
     * @return the override ID
     */
    public UUID getOverrideId() {
        return overrideId;
    }

    /**
     * Gets the member ID.
     *
     * @return the member ID
     */
    public UUID getMemberId() {
        return memberId;
    }
}
