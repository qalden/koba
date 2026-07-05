package tz.co.kobatrust.reconciliation.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.reconciliation.domain.aggregate.ReconciliationCycle;
import tz.co.kobatrust.reconciliation.domain.service.ReconciliationStateMachine;
import tz.co.kobatrust.reconciliation.domain.value.ReconciliationStatus;

/**
 * Integration tests for reconciliation workflow.
 *
 * Tests the complete lifecycle: sync → parsing → matching → resolution.
 * Verifies state machine transitions and invariant enforcement.
 */
public final class ReconciliationWorkflowIntegrationTest {

    private ReconciliationCycle cycle;
    private UUID groupId;

    @BeforeEach
    public void setUp() {
        groupId = UUID.randomUUID();
    }

    @Test
    public void testCompleteReconciliationWorkflow() {
        BigDecimal bookBalance = new BigDecimal("95000");
        BigDecimal externalBalance = new BigDecimal("100000");

        cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            externalBalance,
            bookBalance
        );

        assertEquals(ReconciliationStatus.PENDING, cycle.getStatus());
        assertTrue(cycle.getVariance().equals(new BigDecimal("5000")));
        assertTrue(cycle.isVarianceUnresolved());

        cycle.transitionTo(
            ReconciliationStatus.PARSING,
            "Excel file received from treasurer"
        );
        assertEquals(ReconciliationStatus.PARSING, cycle.getStatus());
        assertEquals(20, cycle.getWorkflowProgress());

        cycle.advanceWorkflow(
            ReconciliationStatus.MATCHING,
            "Parsed 250 transactions from Excel"
        );
        assertEquals(ReconciliationStatus.MATCHING, cycle.getStatus());
        assertEquals(40, cycle.getWorkflowProgress());

        cycle.advanceWorkflow(
            ReconciliationStatus.VARIANCE_RESOLUTION,
            "Matched 248 transactions, 2 unmatched from Excel"
        );
        assertEquals(ReconciliationStatus.VARIANCE_RESOLUTION, cycle.getStatus());
        assertEquals(60, cycle.getWorkflowProgress());

        cycle.advanceWorkflow(
            ReconciliationStatus.AUDIT_LOG,
            "Unmatched items reviewed, variance confirmed at 5000"
        );
        assertEquals(ReconciliationStatus.AUDIT_LOG, cycle.getStatus());
        assertEquals(80, cycle.getWorkflowProgress());

        cycle.resolveVariance(
            "Manual adjustment: 2 pending deposits identified, "
            + "variance resolved to zero"
        );
        assertEquals(ReconciliationStatus.RESOLVED, cycle.getStatus());
        assertEquals(100, cycle.getWorkflowProgress());
        assertFalse(cycle.isVarianceUnresolved());
    }

    @Test
    public void testWorkflowWithFailureRecovery() {
        cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            new BigDecimal("100000"),
            new BigDecimal("95000")
        );

        cycle.transitionTo(ReconciliationStatus.PARSING, "Started");
        cycle.advanceWorkflow(ReconciliationStatus.MATCHING, "Matching...");

        cycle.markAsFailed("Database connection timeout during matching");

        assertEquals(ReconciliationStatus.FAILED, cycle.getStatus());
        assertTrue(cycle.getResolutionNotes().contains("Database connection timeout"));
    }

    @Test
    public void testWorkflowWithOverride() {
        cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            new BigDecimal("100000"),
            new BigDecimal("95000")
        );

        assertEquals(ReconciliationStatus.PENDING, cycle.getStatus());

        cycle.approveWithOverride(
            "Variance of 5000 approved by treasurer. "
            + "Pending deposits expected by end of week."
        );

        assertEquals(ReconciliationStatus.APPROVED_WITH_OVERRIDE, cycle.getStatus());
        assertTrue(cycle.getResolutionNotes()
            .contains("Pending deposits expected"));
        assertFalse(cycle.isVarianceUnresolved());
    }

    @Test
    public void testWorkflowProgressTracking() {
        cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            new BigDecimal("100000"),
            new BigDecimal("95000")
        );

        assertEquals(0, cycle.getWorkflowProgress());

        cycle.transitionTo(ReconciliationStatus.PARSING, "Start");
        assertEquals(20, cycle.getWorkflowProgress());

        cycle.transitionTo(ReconciliationStatus.MATCHING, "Next");
        assertEquals(40, cycle.getWorkflowProgress());

        cycle.transitionTo(ReconciliationStatus.VARIANCE_RESOLUTION, "Next");
        assertEquals(60, cycle.getWorkflowProgress());

        cycle.transitionTo(ReconciliationStatus.AUDIT_LOG, "Next");
        assertEquals(80, cycle.getWorkflowProgress());

        cycle.resolveVariance("Final");
        assertEquals(100, cycle.getWorkflowProgress());
    }

    @Test
    public void testStateTransitionValidation() {
        cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            new BigDecimal("100000"),
            new BigDecimal("95000")
        );

        assertTrue(ReconciliationStateMachine.isValidTransition(
            ReconciliationStatus.PENDING,
            ReconciliationStatus.PARSING
        ));

        assertTrue(ReconciliationStateMachine.isValidTransition(
            ReconciliationStatus.PARSING,
            ReconciliationStatus.MATCHING
        ));

        assertTrue(ReconciliationStateMachine.isValidTransition(
            ReconciliationStatus.MATCHING,
            ReconciliationStatus.VARIANCE_RESOLUTION
        ));

        assertFalse(ReconciliationStateMachine.isValidTransition(
            ReconciliationStatus.PARSING,
            ReconciliationStatus.VARIANCE_RESOLUTION
        ));
    }

    @Test
    public void testVarianceZeroResolution() {
        cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            new BigDecimal("100000"),
            new BigDecimal("100000")
        );

        assertEquals(ReconciliationStatus.RESOLVED, cycle.getStatus());
        assertEquals(BigDecimal.ZERO, cycle.getVariance());
        assertFalse(cycle.isVarianceUnresolved());
        assertEquals(100, cycle.getWorkflowProgress());
    }

    @Test
    public void testEventGeneration() {
        cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            new BigDecimal("100000"),
            new BigDecimal("95000")
        );

        assertEquals(1, cycle.getDomainEvents().size());

        cycle.transitionTo(ReconciliationStatus.PARSING, "Started");

        assertEquals(2, cycle.getDomainEvents().size());
        var lastEvent = cycle.getDomainEvents().get(1);
        assertNotNull(lastEvent);
    }

    @Test
    public void testMultipleTransitionsPreserveHistory() {
        cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            new BigDecimal("100000"),
            new BigDecimal("95000")
        );

        int initialEventCount = cycle.getDomainEvents().size();

        cycle.transitionTo(ReconciliationStatus.PARSING, "Event 1");
        assertEquals(initialEventCount + 1, cycle.getDomainEvents().size());

        cycle.transitionTo(ReconciliationStatus.MATCHING, "Event 2");
        assertEquals(initialEventCount + 2, cycle.getDomainEvents().size());

        cycle.transitionTo(ReconciliationStatus.VARIANCE_RESOLUTION, "Event 3");
        assertEquals(initialEventCount + 3, cycle.getDomainEvents().size());
    }

    @Test
    public void testVarianceCalculation() {
        BigDecimal external = new BigDecimal("150000");
        BigDecimal book = new BigDecimal("145000");

        cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            external,
            book
        );

        assertEquals(new BigDecimal("5000"), cycle.getVariance());
        assertEquals(external, cycle.getExternalBalance());
        assertEquals(book, cycle.getBookBalance());
    }

    @Test
    public void testNegativeVariance() {
        BigDecimal external = new BigDecimal("90000");
        BigDecimal book = new BigDecimal("95000");

        cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            external,
            book
        );

        assertEquals(new BigDecimal("-5000"), cycle.getVariance());
        assertTrue(cycle.isVarianceUnresolved());
    }
}
