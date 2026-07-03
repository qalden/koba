package tz.co.kobatrust.reconciliation.domain.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/** Event emitted when a negative pool disbursement override is approved. */
public final class NegativePoolOverrideApproved extends DomainEvent {
    private final UUID groupId;
    private final UUID memberId;
    private final BigDecimal amount;
    private final LocalDateTime expiresAt;

    /**
     * Constructs a NegativePoolOverrideApproved event.
     *
     * @param aggregateId the override aggregate ID
     * @param groupIdParam the group ID
     * @param memberIdParam the member ID
     * @param amountParam the override amount
     * @param expiresAtParam the expiration time
     */
    public NegativePoolOverrideApproved(
        final UUID aggregateId,
        final UUID groupIdParam,
        final UUID memberIdParam,
        final BigDecimal amountParam,
        final LocalDateTime expiresAtParam
    ) {
        super(aggregateId, "ApprovedOverride");
        this.groupId = groupIdParam;
        this.memberId = memberIdParam;
        this.amount = amountParam;
        this.expiresAt = expiresAtParam;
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
     * Gets the member ID.
     *
     * @return the member ID
     */
    public UUID getMemberId() {
        return memberId;
    }

    /**
     * Gets the override amount.
     *
     * @return the override amount
     */
    public BigDecimal getAmount() {
        return amount;
    }

    /**
     * Gets the expiration time.
     *
     * @return the expiration time
     */
    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }
}
