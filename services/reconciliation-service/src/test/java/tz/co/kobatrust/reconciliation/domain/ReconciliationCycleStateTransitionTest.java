package tz.co.kobatrust.reconciliation.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.reconciliation.domain.aggregate.ReconciliationCycle;
import tz.co.kobatrust.reconciliation.domain.event.ReconciliationStateTransitioned;
import tz.co.kobatrust.reconciliation.domain.service.ReconciliationStateMachine;
import tz.co.kobatrust.reconciliation.domain.value.ReconciliationStatus;

/**
 * Unit tests for ReconciliationCycle state transitions.
 *
 * Verifies the aggregate enforces state machine rules and emits events.
 */
public final class ReconciliationCycleStateTransitionTest {

    private ReconciliationCycle cycle;
    private UUID groupId;

    @BeforeEach
    public void setUp() {
        groupId = UUID.randomUUID();
        cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            new BigDecimal("1000"),
            new BigDecimal("900")
        );
    }

    @Test
    public void testTransitionFromPendingToResolved() {
        cycle.resolveVariance("Manual correction applied");

        assertEquals(ReconciliationStatus.RESOLVED, cycle.getStatus());
        assertNotNull(cycle.getResolvedAt());
    }

    @Test
    public void testAdvanceWorkflowThroughStates() {
        cycle.transitionTo(
            ReconciliationStatus.PARSING,
            "Excel file received"
        );
        assertEquals(ReconciliationStatus.PARSING, cycle.getStatus());

        cycle.advanceWorkflow(
            ReconciliationStatus.MATCHING,
            "Parsed 150 transactions"
        );
        assertEquals(ReconciliationStatus.MATCHING, cycle.getStatus());

        cycle.advanceWorkflow(
            ReconciliationStatus.VARIANCE_RESOLUTION,
            "12 unmatched, variance = 5000"
        );
        assertEquals(ReconciliationStatus.VARIANCE_RESOLUTION, cycle.getStatus());

        cycle.advanceWorkflow(
            ReconciliationStatus.AUDIT_LOG,
            "Recording audit trail"
        );
        assertEquals(ReconciliationStatus.AUDIT_LOG, cycle.getStatus());

        cycle.advanceWorkflow(
            ReconciliationStatus.RESOLVED,
            "Reconciliation complete"
        );
        assertEquals(ReconciliationStatus.RESOLVED, cycle.getStatus());
    }

    @Test
    public void testCannotSkipPhasesInWorkflow() {
        cycle.transitionTo(
            ReconciliationStatus.PARSING,
            "Started"
        );

        assertThrows(
            ReconciliationStateMachine.InvalidReconciliationStateException.class,
            () -> cycle.transitionTo(
                ReconciliationStatus.AUDIT_LOG,
                "Skip to end"
            )
        );
    }

    @Test
    public void testTransitionEmitsStateChangedEvent() {
        cycle.transitionTo(
            ReconciliationStatus.PARSING,
            "Test transition"
        );

        var events = cycle.getDomainEvents();
        ReconciliationStateTransitioned stateEvent = (ReconciliationStateTransitioned)
            events.stream()
                .filter(e -> e instanceof ReconciliationStateTransitioned)
                .findFirst()
                .orElse(null);

        assertNotNull(stateEvent);
        assertEquals(ReconciliationStatus.PENDING, stateEvent.getFromStatus());
        assertEquals(ReconciliationStatus.PARSING, stateEvent.getToStatus());
    }

    @Test
    public void testFailureTransitionFromAnyPhase() {
        cycle.transitionTo(
            ReconciliationStatus.PARSING,
            "Started"
        );
        cycle.transitionTo(
            ReconciliationStatus.MATCHING,
            "Matching transactions"
        );

        cycle.markAsFailed("Database connection lost");

        assertEquals(ReconciliationStatus.FAILED, cycle.getStatus());
    }

    @Test
    public void testCannotTransitionFromTerminalState() {
        cycle.resolveVariance("Done");
        assertEquals(ReconciliationStatus.RESOLVED, cycle.getStatus());

        assertThrows(
            ReconciliationStateMachine.InvalidReconciliationStateException.class,
            () -> cycle.transitionTo(
                ReconciliationStatus.PARSING,
                "Restart"
            )
        );
    }

    @Test
    public void testWorkflowProgressTracking() {
        assertEquals(0, cycle.getWorkflowProgress());

        cycle.transitionTo(ReconciliationStatus.PARSING, "Start");
        assertEquals(20, cycle.getWorkflowProgress());

        cycle.advanceWorkflow(ReconciliationStatus.MATCHING, "Continue");
        assertEquals(40, cycle.getWorkflowProgress());

        cycle.advanceWorkflow(ReconciliationStatus.VARIANCE_RESOLUTION, "Continue");
        assertEquals(60, cycle.getWorkflowProgress());

        cycle.advanceWorkflow(ReconciliationStatus.AUDIT_LOG, "Continue");
        assertEquals(80, cycle.getWorkflowProgress());

        cycle.advanceWorkflow(ReconciliationStatus.RESOLVED, "Done");
        assertEquals(100, cycle.getWorkflowProgress());
    }

    @Test
    public void testApproveWithOverrideTransition() {
        cycle.approveWithOverride("Approved by treasurer");

        assertEquals(ReconciliationStatus.APPROVED_WITH_OVERRIDE, cycle.getStatus());
        assertNotNull(cycle.getResolvedAt());
    }
}
