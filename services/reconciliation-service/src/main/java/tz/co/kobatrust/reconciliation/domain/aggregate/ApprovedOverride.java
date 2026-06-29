package tz.co.kobatrust.reconciliation.domain.aggregate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import tz.co.kobatrust.reconciliation.domain.event.DomainEvent;
import tz.co.kobatrust.reconciliation.domain.event.NegativePoolOverrideApproved;
import tz.co.kobatrust.reconciliation.domain.event.NegativePoolOverrideUsed;
import tz.co.kobatrust.reconciliation.domain.value.OverrideStatus;

/**
 * ApprovedOverride aggregate: manages negative-pool disbursement exceptions with time-based expiry.
 *
 * INVARIANTS:
 * 1. disbursementAmount > 0 (enforced at factory)
 * 2. expiresAt > now at creation time (enforced at factory)
 * 3. An override can ONLY be used once (status: ACTIVE → USED)
 * 4. Once status is USED or EXPIRED, it cannot be reactivated
 * 5. isActive() = (status == ACTIVE AND !isExpired()) — used by repository queries
 * 6. Each override is per member, per group, with a fixed expiry window
 *
 * FLOW:
 * - Factory: approveForMember() creates ACTIVE override, emits NegativePoolOverrideApproved
 * - Domain service (ReconciliationGuardrailService) returns this override without mutating
 * - Application layer (use case) calls markUsed() + repository.save() atomically
 * - markUsed() changes status to USED, emits NegativePoolOverrideUsed (idempotent safe)
 *
 * CRITICAL: markUsed() is called ONLY by application layer, NOT by domain service.
 * This ensures overrides cannot be reused across multiple disbursement transactions.
 */
public class ApprovedOverride {

    private final UUID id;
    private final UUID groupId;
    private final UUID memberId;
    private final BigDecimal disbursementAmount;
    private final LocalDateTime approvedAt;
    private final LocalDateTime expiresAt;
    private final String approvedBy;
    private final String reason;
    private OverrideStatus status;
    private final List<DomainEvent> domainEvents;

    private ApprovedOverride(
        UUID id,
        UUID groupId,
        UUID memberId,
        BigDecimal disbursementAmount,
        LocalDateTime approvedAt,
        LocalDateTime expiresAt,
        String approvedBy,
        String reason,
        OverrideStatus status
    ) {
        this.id = id;
        this.groupId = groupId;
        this.memberId = memberId;
        this.disbursementAmount = disbursementAmount;
        this.approvedAt = approvedAt;
        this.expiresAt = expiresAt;
        this.approvedBy = approvedBy;
        this.reason = reason;
        this.status = status;
        this.domainEvents = new ArrayList<>();
    }

    public static ApprovedOverride approveForMember(
        UUID groupId,
        UUID memberId,
        BigDecimal amount,
        LocalDateTime expiresAt,
        String approvedBy,
        String reason
    ) {
        if (groupId == null || memberId == null || amount == null || expiresAt == null || approvedBy == null) {
            throw new IllegalArgumentException("All override fields are required");
        }
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Disbursement amount must be positive");
        }
        if (!expiresAt.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Override expiration time must be in the future");
        }

        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        ApprovedOverride override = new ApprovedOverride(
            id,
            groupId,
            memberId,
            amount,
            now,
            expiresAt,
            approvedBy,
            reason,
            OverrideStatus.ACTIVE
        );

        override.recordEvent(new NegativePoolOverrideApproved(
            id,
            groupId,
            memberId,
            amount,
            expiresAt
        ));

        return override;
    }

    public static ApprovedOverride reconstitute(
        UUID id,
        UUID groupId,
        UUID memberId,
        BigDecimal disbursementAmount,
        LocalDateTime approvedAt,
        LocalDateTime expiresAt,
        String approvedBy,
        String reason,
        String status
    ) {
        return new ApprovedOverride(
            id,
            groupId,
            memberId,
            disbursementAmount,
            approvedAt,
            expiresAt,
            approvedBy,
            reason,
            OverrideStatus.valueOf(status)
        );
    }

    public boolean isActive() {
        return status == OverrideStatus.ACTIVE && !isExpired();
    }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiresAt);
    }

    public void markUsed() {
        if (status != OverrideStatus.ACTIVE) {
            throw new InvalidOverrideStateException("Only ACTIVE overrides can be marked used");
        }
        this.status = OverrideStatus.USED;

        recordEvent(new NegativePoolOverrideUsed(id, groupId, id, memberId));
    }

    public UUID getId() {
        return id;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public UUID getMemberId() {
        return memberId;
    }

    public BigDecimal getDisbursementAmount() {
        return disbursementAmount;
    }

    public LocalDateTime getApprovedAt() {
        return approvedAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public String getApprovedBy() {
        return approvedBy;
    }

    public String getReason() {
        return reason;
    }

    public OverrideStatus getStatus() {
        return status;
    }

    public List<DomainEvent> getDomainEvents() {
        return new ArrayList<>(domainEvents);
    }

    private void recordEvent(DomainEvent event) {
        domainEvents.add(event);
    }

    public static class InvalidOverrideStateException extends RuntimeException {
        public InvalidOverrideStateException(String message) {
            super(message);
        }
    }
}
