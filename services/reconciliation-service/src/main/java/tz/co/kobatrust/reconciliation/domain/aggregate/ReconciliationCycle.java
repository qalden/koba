package tz.co.kobatrust.reconciliation.domain.aggregate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import tz.co.kobatrust.reconciliation.domain.event.DomainEvent;
import tz.co.kobatrust.reconciliation.domain.event.ReconciliationStateTransitioned;
import tz.co.kobatrust.reconciliation.domain.event.VarianceApprovedWithOverride;
import tz.co.kobatrust.reconciliation.domain.event.VarianceResolved;
import tz.co.kobatrust.reconciliation.domain.event.VarianceSynced;
import tz.co.kobatrust.reconciliation.domain.service.ReconciliationStateMachine;
import tz.co.kobatrust.reconciliation.domain.value.ReconciliationStatus;

/**
 * ReconciliationCycle aggregate: tracks book-vs-bank variance and its resolution.
 *
 * INVARIANTS:
 * 1. variance = externalBalance - bookBalance (computed, never mutated directly)
 * 2. If variance != 0, status must be PENDING or APPROVED_WITH_OVERRIDE
 * 3. If variance == 0, status must be RESOLVED
 * 4. Once status is RESOLVED or APPROVED_WITH_OVERRIDE, it cannot revert to PENDING
 * 5. All operations on a group are blocked while variance is PENDING (enforced by ReconciliationGuardrailService)
 *
 * STATUS TRANSITIONS:
 * - PENDING (initial, variance != 0) → RESOLVED (manual fix) or APPROVED_WITH_OVERRIDE (approved waiver)
 * - Never returns to PENDING once left
 */
public class ReconciliationCycle {

    private final UUID id;
    private final UUID groupId;
    private final BigDecimal bookBalance;
    private final BigDecimal externalBalance;
    private final BigDecimal variance;
    private ReconciliationStatus status;
    private final LocalDateTime syncedAt;
    private LocalDateTime resolvedAt;
    private String resolutionNotes;
    private final List<DomainEvent> domainEvents;

    private ReconciliationCycle(
        UUID id,
        UUID groupId,
        BigDecimal bookBalance,
        BigDecimal externalBalance,
        BigDecimal variance,
        ReconciliationStatus status,
        LocalDateTime syncedAt,
        LocalDateTime resolvedAt,
        String resolutionNotes
    ) {
        this.id = id;
        this.groupId = groupId;
        this.bookBalance = bookBalance;
        this.externalBalance = externalBalance;
        this.variance = variance;
        this.status = status;
        this.syncedAt = syncedAt;
        this.resolvedAt = resolvedAt;
        this.resolutionNotes = resolutionNotes;
        this.domainEvents = new ArrayList<>();
    }

    public static ReconciliationCycle syncFromExternal(
        UUID groupId,
        BigDecimal externalBalance,
        BigDecimal bookBalance
    ) {
        if (groupId == null || externalBalance == null || bookBalance == null) {
            throw new IllegalArgumentException("Group ID, external balance, and book balance cannot be null");
        }

        UUID id = UUID.randomUUID();
        BigDecimal variance = externalBalance.subtract(bookBalance);
        ReconciliationStatus status = variance.signum() == 0 ? ReconciliationStatus.RESOLVED : ReconciliationStatus.PENDING;
        LocalDateTime now = LocalDateTime.now();

        ReconciliationCycle cycle = new ReconciliationCycle(
            id,
            groupId,
            bookBalance,
            externalBalance,
            variance,
            status,
            now,
            status == ReconciliationStatus.RESOLVED ? now : null,
            null
        );

        cycle.recordEvent(new VarianceSynced(
            id,
            groupId,
            variance,
            externalBalance,
            bookBalance
        ));

        return cycle;
    }

    public static ReconciliationCycle reconstitute(
        UUID id,
        UUID groupId,
        BigDecimal bookBalance,
        BigDecimal externalBalance,
        BigDecimal variance,
        String status,
        LocalDateTime syncedAt,
        LocalDateTime resolvedAt,
        String resolutionNotes
    ) {
        return new ReconciliationCycle(
            id,
            groupId,
            bookBalance,
            externalBalance,
            variance,
            ReconciliationStatus.valueOf(status),
            syncedAt,
            resolvedAt,
            resolutionNotes
        );
    }

    public void resolveVariance(String notes) {
        if (status == ReconciliationStatus.RESOLVED || status == ReconciliationStatus.APPROVED_WITH_OVERRIDE) {
            throw new InvalidReconciliationStateException("Cannot resolve already resolved cycle");
        }
        this.status = ReconciliationStatus.RESOLVED;
        this.resolvedAt = LocalDateTime.now();
        this.resolutionNotes = notes;

        recordEvent(new VarianceResolved(id, groupId, notes));
    }

    public void approveWithOverride(String reason) {
        if (status == ReconciliationStatus.RESOLVED || status == ReconciliationStatus.APPROVED_WITH_OVERRIDE) {
            throw new InvalidReconciliationStateException("Cannot approve already resolved cycle");
        }
        this.status = ReconciliationStatus.APPROVED_WITH_OVERRIDE;
        this.resolvedAt = LocalDateTime.now();
        this.resolutionNotes = reason;

        recordEvent(new VarianceApprovedWithOverride(id, groupId, reason));
    }

    /**
     * Transition to next workflow state using state machine validation.
     *
     * @param nextStatus the desired next status
     * @param reason the reason for transition
     * @throws InvalidReconciliationStateException if transition is invalid
     */
    public void transitionTo(
        final ReconciliationStatus nextStatus,
        final String reason
    ) {
        ReconciliationStateMachine.validateTransition(status, nextStatus);

        ReconciliationStatus previousStatus = this.status;
        this.status = nextStatus;
        this.resolutionNotes = reason;

        recordEvent(new ReconciliationStateTransitioned(
            id,
            groupId,
            previousStatus,
            nextStatus,
            reason,
            LocalDateTime.now()
        ));
    }

    /**
     * Transition through Excel workflow: PARSING → MATCHING → VARIANCE_RESOLUTION → AUDIT_LOG.
     *
     * @param nextStatus the next workflow state
     * @param reason human-readable reason for transition
     */
    public void advanceWorkflow(
        final ReconciliationStatus nextStatus,
        final String reason
    ) {
        transitionTo(nextStatus, reason);
    }

    /**
     * Fail the reconciliation workflow.
     *
     * @param errorMessage the error that caused the failure
     */
    public void markAsFailed(final String errorMessage) {
        if (status.isTerminal()) {
            throw new InvalidReconciliationStateException(
                "Cannot mark terminal state as failed: " + status
            );
        }
        transitionTo(ReconciliationStatus.FAILED, "Error: " + errorMessage);
    }

    /**
     * Get current progress in workflow (0-100).
     *
     * @return progress percentage
     */
    public int getWorkflowProgress() {
        return ReconciliationStateMachine.getProgressPercentage(status);
    }

    public boolean isVarianceUnresolved() {
        return status != ReconciliationStatus.RESOLVED && status != ReconciliationStatus.APPROVED_WITH_OVERRIDE;
    }

    public UUID getId() {
        return id;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public BigDecimal getBookBalance() {
        return bookBalance;
    }

    public BigDecimal getExternalBalance() {
        return externalBalance;
    }

    public BigDecimal getVariance() {
        return variance;
    }

    public ReconciliationStatus getStatus() {
        return status;
    }

    public LocalDateTime getSyncedAt() {
        return syncedAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public String getResolutionNotes() {
        return resolutionNotes;
    }

    public List<DomainEvent> getDomainEvents() {
        return new ArrayList<>(domainEvents);
    }

    private void recordEvent(DomainEvent event) {
        domainEvents.add(event);
    }

    public static class InvalidReconciliationStateException extends RuntimeException {
        public InvalidReconciliationStateException(String message) {
            super(message);
        }
    }
}
