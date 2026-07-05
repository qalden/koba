package tz.co.kobatrust.reconciliation.domain.service;

import java.util.EnumSet;
import java.util.Set;
import tz.co.kobatrust.reconciliation.domain.value.ReconciliationStatus;

/**
 * State machine for Excel reconciliation workflow.
 *
 * Defines valid state transitions and enforces workflow constraints.
 * Ensures reconciliation moves forward through distinct phases:
 * PARSING → MATCHING → VARIANCE_RESOLUTION → AUDIT_LOG → (RESOLVED | APPROVED_WITH_OVERRIDE | FAILED)
 *
 * INVARIANTS:
 * 1. Once terminal state reached (RESOLVED, APPROVED_WITH_OVERRIDE, FAILED), no further transitions
 * 2. Can only transition to defined next states
 * 3. Cannot skip phases in the workflow
 */
public final class ReconciliationStateMachine {

    private static final Set<ReconciliationStatus> INITIAL_STATES =
        EnumSet.of(ReconciliationStatus.PARSING, ReconciliationStatus.PENDING);

    /**
     * Get valid next states from current state.
     *
     * @param currentStatus current reconciliation status
     * @return set of valid next states
     * @throws InvalidReconciliationStateException if in terminal state
     */
    public static Set<ReconciliationStatus> getValidNextStates(
        final ReconciliationStatus currentStatus
    ) {
        if (currentStatus.isTerminal()) {
            throw new InvalidReconciliationStateException(
                "Cannot transition from terminal state: " + currentStatus
            );
        }

        return switch (currentStatus) {
            case PARSING -> EnumSet.of(
                ReconciliationStatus.MATCHING,
                ReconciliationStatus.FAILED
            );
            case MATCHING -> EnumSet.of(
                ReconciliationStatus.VARIANCE_RESOLUTION,
                ReconciliationStatus.FAILED
            );
            case VARIANCE_RESOLUTION -> EnumSet.of(
                ReconciliationStatus.AUDIT_LOG,
                ReconciliationStatus.FAILED
            );
            case AUDIT_LOG -> EnumSet.of(
                ReconciliationStatus.RESOLVED,
                ReconciliationStatus.APPROVED_WITH_OVERRIDE,
                ReconciliationStatus.FAILED
            );
            case PENDING -> EnumSet.of(
                ReconciliationStatus.RESOLVED,
                ReconciliationStatus.APPROVED_WITH_OVERRIDE,
                ReconciliationStatus.FAILED
            );
            case RESOLVED, APPROVED_WITH_OVERRIDE, FAILED ->
                throw new InvalidReconciliationStateException(
                    "Terminal state cannot transition: " + currentStatus
                );
        };
    }

    /**
     * Validate if transition is allowed.
     *
     * @param fromStatus current status
     * @param toStatus desired status
     * @return true if transition is valid
     */
    public static boolean isValidTransition(
        final ReconciliationStatus fromStatus,
        final ReconciliationStatus toStatus
    ) {
        if (fromStatus.isTerminal()) {
            return false;
        }
        return getValidNextStates(fromStatus).contains(toStatus);
    }

    /**
     * Validate transition or throw exception.
     *
     * @param fromStatus current status
     * @param toStatus desired status
     * @throws InvalidReconciliationStateException if transition is invalid
     */
    public static void validateTransition(
        final ReconciliationStatus fromStatus,
        final ReconciliationStatus toStatus
    ) {
        if (!isValidTransition(fromStatus, toStatus)) {
            throw new InvalidReconciliationStateException(
                String.format(
                    "Invalid transition: %s → %s",
                    fromStatus,
                    toStatus
                )
            );
        }
    }

    /**
     * Check if status is an initial workflow state.
     *
     * @param status the status to check
     * @return true if initial state
     */
    public static boolean isInitialState(final ReconciliationStatus status) {
        return INITIAL_STATES.contains(status);
    }

    /**
     * Get progress percentage for current state (0-100).
     *
     * @param status current reconciliation status
     * @return progress percentage
     */
    public static int getProgressPercentage(final ReconciliationStatus status) {
        return switch (status) {
            case PARSING -> 20;
            case MATCHING -> 40;
            case VARIANCE_RESOLUTION -> 60;
            case AUDIT_LOG -> 80;
            case RESOLVED, APPROVED_WITH_OVERRIDE -> 100;
            case PENDING -> 0;
            case FAILED -> 0;
        };
    }

    private ReconciliationStateMachine() {
        // Utility class
    }

    public static class InvalidReconciliationStateException extends RuntimeException {
        public InvalidReconciliationStateException(final String message) {
            super(message);
        }
    }
}
