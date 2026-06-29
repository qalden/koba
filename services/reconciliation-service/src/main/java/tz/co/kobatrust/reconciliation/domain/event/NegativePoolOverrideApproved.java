package tz.co.kobatrust.reconciliation.domain.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class NegativePoolOverrideApproved extends DomainEvent {
    private final UUID groupId;
    private final UUID memberId;
    private final BigDecimal amount;
    private final LocalDateTime expiresAt;

    public NegativePoolOverrideApproved(UUID aggregateId, UUID groupId, UUID memberId, BigDecimal amount, LocalDateTime expiresAt) {
        super(aggregateId, "ApprovedOverride");
        this.groupId = groupId;
        this.memberId = memberId;
        this.amount = amount;
        this.expiresAt = expiresAt;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public UUID getMemberId() {
        return memberId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }
}
