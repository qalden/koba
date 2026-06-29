package tz.co.kobatrust.reconciliation.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.reconciliation.domain.aggregate.ReconciliationCycle;
import tz.co.kobatrust.reconciliation.domain.event.VarianceApprovedWithOverride;
import tz.co.kobatrust.reconciliation.domain.event.VarianceResolved;
import tz.co.kobatrust.reconciliation.domain.event.VarianceSynced;
import tz.co.kobatrust.reconciliation.domain.value.ReconciliationStatus;

public class ReconciliationCycleTest {

    private static final UUID GROUP_ID = UUID.randomUUID();
    private static final BigDecimal BOOK_BALANCE = BigDecimal.valueOf(1_000_000);
    private static final BigDecimal EXTERNAL_BALANCE = BigDecimal.valueOf(1_000_000);

    @Test
    public void syncFromExternalWithZeroVarianceSetsStatusResolved() {
        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            GROUP_ID,
            EXTERNAL_BALANCE,
            BOOK_BALANCE
        );

        assertEquals(ReconciliationStatus.RESOLVED, cycle.getStatus());
        assertTrue(cycle.getVariance().signum() == 0);
    }

    @Test
    public void syncFromExternalWithNonZeroVarianceSetsStatusPending() {
        BigDecimal externalBalance = BigDecimal.valueOf(1_050_000);

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            GROUP_ID,
            externalBalance,
            BOOK_BALANCE
        );

        assertEquals(ReconciliationStatus.PENDING, cycle.getStatus());
        assertEquals(0, BigDecimal.valueOf(50_000).compareTo(cycle.getVariance()));
    }

    @Test
    public void varianceComputedAsExternalMinusBook() {
        BigDecimal external = BigDecimal.valueOf(1_100_000);
        BigDecimal book = BigDecimal.valueOf(1_000_000);

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(GROUP_ID, external, book);

        assertEquals(0, BigDecimal.valueOf(100_000).compareTo(cycle.getVariance()));
    }

    @Test
    public void syncFromExternalEmitsVarianceSyncedEvent() {
        BigDecimal external = BigDecimal.valueOf(1_050_000);

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(GROUP_ID, external, BOOK_BALANCE);

        assertEquals(1, cycle.getDomainEvents().size());
        assertTrue(cycle.getDomainEvents().get(0) instanceof VarianceSynced);
        VarianceSynced event = (VarianceSynced) cycle.getDomainEvents().get(0);
        assertEquals(GROUP_ID, event.getGroupId());
        assertEquals(0, BigDecimal.valueOf(50_000).compareTo(event.getVariance()));
    }

    @Test
    public void resolveVarianceChangesStatusToResolved() {
        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            GROUP_ID,
            BigDecimal.valueOf(1_050_000),
            BOOK_BALANCE
        );

        cycle.resolveVariance("Manual adjustment processed");

        assertEquals(ReconciliationStatus.RESOLVED, cycle.getStatus());
        assertNotNull(cycle.getResolvedAt());
        assertEquals("Manual adjustment processed", cycle.getResolutionNotes());
    }

    @Test
    public void resolveVarianceEmitsVarianceResolvedEvent() {
        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            GROUP_ID,
            BigDecimal.valueOf(1_050_000),
            BOOK_BALANCE
        );

        cycle.resolveVariance("Admin override");

        assertEquals(2, cycle.getDomainEvents().size());
        assertTrue(cycle.getDomainEvents().get(1) instanceof VarianceResolved);
        VarianceResolved event = (VarianceResolved) cycle.getDomainEvents().get(1);
        assertEquals("Admin override", event.getResolutionNotes());
    }

    @Test
    public void resolveVarianceThrowsWhenAlreadyResolved() {
        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(GROUP_ID, EXTERNAL_BALANCE, BOOK_BALANCE);

        assertThrows(
            ReconciliationCycle.InvalidReconciliationStateException.class,
            () -> cycle.resolveVariance("Should fail")
        );
    }

    @Test
    public void approveWithOverrideChangesStatusToApprovedWithOverride() {
        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            GROUP_ID,
            BigDecimal.valueOf(1_050_000),
            BOOK_BALANCE
        );

        cycle.approveWithOverride("Treasury approved waiver");

        assertEquals(ReconciliationStatus.APPROVED_WITH_OVERRIDE, cycle.getStatus());
        assertNotNull(cycle.getResolvedAt());
    }

    @Test
    public void approveWithOverrideEmitsVarianceApprovedWithOverrideEvent() {
        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            GROUP_ID,
            BigDecimal.valueOf(1_050_000),
            BOOK_BALANCE
        );

        cycle.approveWithOverride("Approved by treasurer");

        assertEquals(2, cycle.getDomainEvents().size());
        assertTrue(cycle.getDomainEvents().get(1) instanceof VarianceApprovedWithOverride);
    }

    @Test
    public void isVarianceUnresolvedReturnsTrueForPendingStatus() {
        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            GROUP_ID,
            BigDecimal.valueOf(1_050_000),
            BOOK_BALANCE
        );

        assertTrue(cycle.isVarianceUnresolved());
    }

    @Test
    public void isVarianceUnresolvedReturnsFalseForResolvedStatus() {
        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(GROUP_ID, EXTERNAL_BALANCE, BOOK_BALANCE);

        assertFalse(cycle.isVarianceUnresolved());
    }

    @Test
    public void isVarianceUnresolvedReturnsFalseForApprovedWithOverrideStatus() {
        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            GROUP_ID,
            BigDecimal.valueOf(1_050_000),
            BOOK_BALANCE
        );
        cycle.approveWithOverride("Approved");

        assertFalse(cycle.isVarianceUnresolved());
    }

    @Test
    public void syncFromExternalThrowsOnNullGroupId() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ReconciliationCycle.syncFromExternal(null, EXTERNAL_BALANCE, BOOK_BALANCE)
        );
    }

    @Test
    public void syncFromExternalThrowsOnNullBalances() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ReconciliationCycle.syncFromExternal(GROUP_ID, null, BOOK_BALANCE)
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> ReconciliationCycle.syncFromExternal(GROUP_ID, EXTERNAL_BALANCE, null)
        );
    }

    @Test
    public void reconstitutesFromPersistenceCorrectly() {
        ReconciliationCycle original = ReconciliationCycle.syncFromExternal(
            GROUP_ID,
            BigDecimal.valueOf(1_050_000),
            BOOK_BALANCE
        );
        original.resolveVariance("Test resolution");

        ReconciliationCycle reconstituted = ReconciliationCycle.reconstitute(
            original.getId(),
            original.getGroupId(),
            original.getBookBalance(),
            original.getExternalBalance(),
            original.getVariance(),
            original.getStatus().name(),
            original.getSyncedAt(),
            original.getResolvedAt(),
            original.getResolutionNotes()
        );

        assertEquals(original.getId(), reconstituted.getId());
        assertEquals(original.getGroupId(), reconstituted.getGroupId());
        assertEquals(original.getStatus(), reconstituted.getStatus());
        assertEquals(original.getResolutionNotes(), reconstituted.getResolutionNotes());
    }
}
