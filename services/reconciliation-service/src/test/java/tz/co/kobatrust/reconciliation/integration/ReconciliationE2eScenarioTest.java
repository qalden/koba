package tz.co.kobatrust.reconciliation.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.reconciliation.domain.aggregate.ReconciliationCycle;
import tz.co.kobatrust.reconciliation.domain.event.DomainEvent;
import tz.co.kobatrust.reconciliation.domain.value.ReconciliationStatus;

/**
 * End-to-end scenario tests for reconciliation workflow.
 *
 * Simulates real-world use cases:
 * 1. Normal resolution workflow
 * 2. Override approval workflow
 * 3. Failure and recovery
 * 4. Multiple reconciliation cycles
 */
public final class ReconciliationE2eScenarioTest {

    /**
     * Scenario: Treasurer uploads Excel, system matches all transactions,
     * variance resolves to zero.
     */
    @Test
    public void scenarioNormalResolution() {
        UUID groupId = UUID.randomUUID();
        BigDecimal bookBalance = new BigDecimal("100000");
        BigDecimal externalBalance = new BigDecimal("100500");

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            externalBalance,
            bookBalance
        );

        assertEquals(new BigDecimal("500"), cycle.getVariance());
        assertTrue(cycle.isVarianceUnresolved());
        assertEquals(ReconciliationStatus.PENDING, cycle.getStatus());

        cycle.transitionTo(
            ReconciliationStatus.PARSING,
            "Excel uploaded: 200 transactions"
        );
        assertEquals(20, cycle.getWorkflowProgress());

        cycle.advanceWorkflow(
            ReconciliationStatus.MATCHING,
            "Matched 198 of 200 transactions"
        );
        assertEquals(40, cycle.getWorkflowProgress());

        cycle.advanceWorkflow(
            ReconciliationStatus.VARIANCE_RESOLUTION,
            "2 unmatched items identified: pending deposits 500"
        );
        assertEquals(60, cycle.getWorkflowProgress());

        cycle.advanceWorkflow(
            ReconciliationStatus.AUDIT_LOG,
            "Variance resolved to zero after matching pending deposits"
        );
        assertEquals(80, cycle.getWorkflowProgress());

        cycle.resolveVariance(
            "Manual entry: pending deposits of 500 confirmed received"
        );

        assertEquals(ReconciliationStatus.RESOLVED, cycle.getStatus());
        assertEquals(100, cycle.getWorkflowProgress());
        assertFalse(cycle.isVarianceUnresolved());
        assertNotNull(cycle.getResolvedAt());

        assertEquals(6, cycle.getDomainEvents().size());
    }

    /**
     * Scenario: Treasurer approves variance with waiver.
     */
    @Test
    public void scenarioOverrideApproval() {
        UUID groupId = UUID.randomUUID();

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            new BigDecimal("150000"),
            new BigDecimal("145000")
        );

        assertEquals(new BigDecimal("5000"), cycle.getVariance());
        assertEquals(ReconciliationStatus.PENDING, cycle.getStatus());

        cycle.approveWithOverride(
            "Treasurer approved: Variance of 5000 due to timing difference. "
            + "Large deposit expected by end of week."
        );

        assertEquals(ReconciliationStatus.APPROVED_WITH_OVERRIDE, cycle.getStatus());
        assertFalse(cycle.isVarianceUnresolved());
        assertNotNull(cycle.getResolvedAt());
        assertTrue(cycle.getResolutionNotes()
            .contains("expected by end of week"));

        assertEquals(2, cycle.getDomainEvents().size());
    }

    /**
     * Scenario: Excel parsing fails mid-workflow, marked as failed,
     * awaits retry.
     */
    @Test
    public void scenarioFailureRecovery() {
        UUID groupId = UUID.randomUUID();

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            new BigDecimal("120000"),
            new BigDecimal("110000")
        );

        cycle.transitionTo(ReconciliationStatus.PARSING, "Excel received");
        assertEquals(ReconciliationStatus.PARSING, cycle.getStatus());

        cycle.advanceWorkflow(
            ReconciliationStatus.MATCHING,
            "Started matching..."
        );
        assertEquals(ReconciliationStatus.MATCHING, cycle.getStatus());

        cycle.markAsFailed(
            "Database connection lost during transaction matching. "
            + "Retry required."
        );

        assertEquals(ReconciliationStatus.FAILED, cycle.getStatus());
        assertTrue(cycle.getResolutionNotes()
            .contains("Database connection lost"));

        assertTrue(cycle.getDomainEvents().stream()
            .anyMatch(e -> e.getClass().getSimpleName()
                .contains("StateTransitioned")));
    }

    /**
     * Scenario: Book and external balance already match at sync time.
     */
    @Test
    public void scenarioAlreadyReconciled() {
        UUID groupId = UUID.randomUUID();
        BigDecimal balance = new BigDecimal("200000");

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            balance,
            balance
        );

        assertEquals(BigDecimal.ZERO, cycle.getVariance());
        assertEquals(ReconciliationStatus.RESOLVED, cycle.getStatus());
        assertEquals(100, cycle.getWorkflowProgress());
        assertFalse(cycle.isVarianceUnresolved());
    }

    /**
     * Scenario: Negative variance (external < book).
     */
    @Test
    public void scenarioNegativeVariance() {
        UUID groupId = UUID.randomUUID();

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            new BigDecimal("80000"),
            new BigDecimal("90000")
        );

        assertEquals(new BigDecimal("-10000"), cycle.getVariance());
        assertTrue(cycle.isVarianceUnresolved());

        cycle.transitionTo(
            ReconciliationStatus.PARSING,
            "Excel shows 10K withdrawal not yet recorded"
        );

        cycle.advanceWorkflow(
            ReconciliationStatus.MATCHING,
            "Matched withdrawal transaction"
        );

        cycle.advanceWorkflow(
            ReconciliationStatus.VARIANCE_RESOLUTION,
            "Withdrawal confirmed in ledger"
        );

        cycle.resolveVariance("Variance resolved: withdrawal recorded");

        assertEquals(ReconciliationStatus.RESOLVED, cycle.getStatus());
        assertFalse(cycle.isVarianceUnresolved());
    }

    /**
     * Scenario: Verify audit trail generation through workflow.
     */
    @Test
    public void scenarioAuditTrailGeneration() {
        UUID groupId = UUID.randomUUID();

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            new BigDecimal("105000"),
            new BigDecimal("100000")
        );

        int eventsAfterSync = cycle.getDomainEvents().size();
        assertTrue(eventsAfterSync >= 1);

        cycle.transitionTo(ReconciliationStatus.PARSING, "Step 1");
        int eventsAfterParsing = cycle.getDomainEvents().size();
        assertEquals(eventsAfterSync + 1, eventsAfterParsing);

        cycle.advanceWorkflow(ReconciliationStatus.MATCHING, "Step 2");
        int eventsAfterMatching = cycle.getDomainEvents().size();
        assertEquals(eventsAfterParsing + 1, eventsAfterMatching);

        cycle.advanceWorkflow(
            ReconciliationStatus.VARIANCE_RESOLUTION,
            "Step 3"
        );
        int eventsAfterVariance = cycle.getDomainEvents().size();
        assertEquals(eventsAfterMatching + 1, eventsAfterVariance);

        cycle.resolveVariance("Step 4");
        int finalEvents = cycle.getDomainEvents().size();
        assertEquals(eventsAfterVariance + 1, finalEvents);

        assertEquals(5, finalEvents);
    }

    /**
     * Scenario: Large variance amounts handled correctly.
     */
    @Test
    public void scenarioLargeAmounts() {
        UUID groupId = UUID.randomUUID();
        BigDecimal bookBalance = new BigDecimal("5000000");
        BigDecimal externalBalance = new BigDecimal("5250000");

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            externalBalance,
            bookBalance
        );

        assertEquals(new BigDecimal("250000"), cycle.getVariance());
        assertTrue(cycle.isVarianceUnresolved());

        cycle.transitionTo(
            ReconciliationStatus.PARSING,
            "Processing 1000+ transactions"
        );
        assertEquals(20, cycle.getWorkflowProgress());
    }

    /**
     * Scenario: Progress percentage progression throughout workflow.
     */
    @Test
    public void scenarioProgressTracking() {
        UUID groupId = UUID.randomUUID();

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            new BigDecimal("100100"),
            new BigDecimal("100000")
        );

        int[] expectedProgress = {0, 20, 40, 60, 80, 100};
        ReconciliationStatus[] statuses = {
            ReconciliationStatus.PENDING,
            ReconciliationStatus.PARSING,
            ReconciliationStatus.MATCHING,
            ReconciliationStatus.VARIANCE_RESOLUTION,
            ReconciliationStatus.AUDIT_LOG,
            ReconciliationStatus.RESOLVED
        };

        assertEquals(expectedProgress[0], cycle.getWorkflowProgress());

        for (int i = 1; i < statuses.length; i++) {
            if (i == statuses.length - 1) {
                cycle.resolveVariance("Complete");
            } else {
                cycle.advanceWorkflow(
                    statuses[i],
                    "Progress to " + statuses[i]
                );
            }

            assertEquals(
                expectedProgress[i],
                cycle.getWorkflowProgress(),
                "Progress at " + statuses[i]
            );
        }
    }
}
