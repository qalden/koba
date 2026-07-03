package tz.co.kobatrust.reconciliation.domain.event;

import java.util.UUID;

/** Event emitted when reconciliation variance is manually resolved. */
public final class VarianceResolved extends DomainEvent {
    private final UUID groupId;
    private final String resolutionNotes;

    /**
     * Constructs a VarianceResolved event.
     *
     * @param aggregateId the reconciliation cycle ID
     * @param groupId the group ID
     * @param resolutionNotes details about the resolution
     */
    public VarianceResolved(final UUID aggregateId, final UUID groupId, final String resolutionNotes) {
        super(aggregateId, "ReconciliationCycle");
        this.groupId = groupId;
        this.resolutionNotes = resolutionNotes;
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
     * Gets the resolution notes.
     *
     * @return the resolution notes
     */
    public String getResolutionNotes() {
        return resolutionNotes;
    }
}
