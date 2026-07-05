package tz.co.kobatrust.reconciliation.domain;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.reconciliation.domain.service.ReconciliationStateMachine;
import tz.co.kobatrust.reconciliation.domain.value.ReconciliationStatus;

/**
 * Unit tests for ReconciliationStateMachine.
 *
 * Verifies state transition rules and workflow constraints.
 */
public final class ReconciliationStateMachineTest {

    @Test
    public void testValidWorkflowTransitions() {
        assertTrue(ReconciliationStateMachine.isValidTransition(
            ReconciliationStatus.PARSING,
            ReconciliationStatus.MATCHING
        ));

        assertTrue(ReconciliationStateMachine.isValidTransition(
            ReconciliationStatus.MATCHING,
            ReconciliationStatus.VARIANCE_RESOLUTION
        ));

        assertTrue(ReconciliationStateMachine.isValidTransition(
            ReconciliationStatus.VARIANCE_RESOLUTION,
            ReconciliationStatus.AUDIT_LOG
        ));

        assertTrue(ReconciliationStateMachine.isValidTransition(
            ReconciliationStatus.AUDIT_LOG,
            ReconciliationStatus.RESOLVED
        ));
    }

    @Test
    public void testCannotSkipPhases() {
        assertFalse(ReconciliationStateMachine.isValidTransition(
            ReconciliationStatus.PARSING,
            ReconciliationStatus.AUDIT_LOG
        ));

        assertFalse(ReconciliationStateMachine.isValidTransition(
            ReconciliationStatus.MATCHING,
            ReconciliationStatus.RESOLVED
        ));
    }

    @Test
    public void testFailureTransitionFromAnyState() {
        assertTrue(ReconciliationStateMachine.isValidTransition(
            ReconciliationStatus.PARSING,
            ReconciliationStatus.FAILED
        ));

        assertTrue(ReconciliationStateMachine.isValidTransition(
            ReconciliationStatus.MATCHING,
            ReconciliationStatus.FAILED
        ));

        assertTrue(ReconciliationStateMachine.isValidTransition(
            ReconciliationStatus.VARIANCE_RESOLUTION,
            ReconciliationStatus.FAILED
        ));
    }

    @Test
    public void testTerminalStatesCannotTransition() {
        assertFalse(ReconciliationStateMachine.isValidTransition(
            ReconciliationStatus.RESOLVED,
            ReconciliationStatus.PARSING
        ));

        assertFalse(ReconciliationStateMachine.isValidTransition(
            ReconciliationStatus.APPROVED_WITH_OVERRIDE,
            ReconciliationStatus.PARSING
        ));

        assertFalse(ReconciliationStateMachine.isValidTransition(
            ReconciliationStatus.FAILED,
            ReconciliationStatus.PARSING
        ));
    }

    @Test
    public void testGetValidNextStatesFromParsing() {
        Set<ReconciliationStatus> validNext =
            ReconciliationStateMachine.getValidNextStates(ReconciliationStatus.PARSING);

        assertTrue(validNext.contains(ReconciliationStatus.MATCHING));
        assertTrue(validNext.contains(ReconciliationStatus.FAILED));
        assertFalse(validNext.contains(ReconciliationStatus.RESOLVED));
    }

    @Test
    public void testGetValidNextStatesFromTerminal() {
        assertThrows(
            ReconciliationStateMachine.InvalidReconciliationStateException.class,
            () -> ReconciliationStateMachine.getValidNextStates(ReconciliationStatus.RESOLVED)
        );
    }

    @Test
    public void testValidateTransitionThrowsOnInvalid() {
        assertThrows(
            ReconciliationStateMachine.InvalidReconciliationStateException.class,
            () -> ReconciliationStateMachine.validateTransition(
                ReconciliationStatus.PARSING,
                ReconciliationStatus.RESOLVED
            )
        );
    }

    @Test
    public void testValidateTransitionSucceeds() {
        assertDoesNotThrow(() -> ReconciliationStateMachine.validateTransition(
            ReconciliationStatus.PARSING,
            ReconciliationStatus.MATCHING
        ));
    }

    @Test
    public void testProgressPercentages() {
        assertTrue(ReconciliationStateMachine.getProgressPercentage(ReconciliationStatus.PARSING) == 20);
        assertTrue(ReconciliationStateMachine.getProgressPercentage(ReconciliationStatus.MATCHING) == 40);
        assertTrue(ReconciliationStateMachine.getProgressPercentage(ReconciliationStatus.VARIANCE_RESOLUTION) == 60);
        assertTrue(ReconciliationStateMachine.getProgressPercentage(ReconciliationStatus.AUDIT_LOG) == 80);
        assertTrue(ReconciliationStateMachine.getProgressPercentage(ReconciliationStatus.RESOLVED) == 100);
    }

    @Test
    public void testIsInitialState() {
        assertTrue(ReconciliationStateMachine.isInitialState(ReconciliationStatus.PARSING));
        assertTrue(ReconciliationStateMachine.isInitialState(ReconciliationStatus.PENDING));
        assertFalse(ReconciliationStateMachine.isInitialState(ReconciliationStatus.MATCHING));
    }

    @Test
    public void testStatusIsTerminal() {
        assertTrue(ReconciliationStatus.RESOLVED.isTerminal());
        assertTrue(ReconciliationStatus.APPROVED_WITH_OVERRIDE.isTerminal());
        assertTrue(ReconciliationStatus.FAILED.isTerminal());
        assertFalse(ReconciliationStatus.PARSING.isTerminal());
    }

    @Test
    public void testStatusIsInProgress() {
        assertTrue(ReconciliationStatus.PARSING.isInProgress());
        assertTrue(ReconciliationStatus.MATCHING.isInProgress());
        assertTrue(ReconciliationStatus.VARIANCE_RESOLUTION.isInProgress());
        assertTrue(ReconciliationStatus.AUDIT_LOG.isInProgress());
        assertFalse(ReconciliationStatus.RESOLVED.isInProgress());
    }
}
