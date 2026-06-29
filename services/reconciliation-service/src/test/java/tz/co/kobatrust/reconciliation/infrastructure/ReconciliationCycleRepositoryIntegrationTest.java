package tz.co.kobatrust.reconciliation.infrastructure;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.r2dbc.DataR2dbcTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import reactor.test.StepVerifier;
import tz.co.kobatrust.reconciliation.domain.aggregate.ReconciliationCycle;
import tz.co.kobatrust.reconciliation.domain.repository.ReconciliationCycleRepository;
import tz.co.kobatrust.reconciliation.domain.value.ReconciliationStatus;
import tz.co.kobatrust.reconciliation.infrastructure.messaging.NoOpEventPublisher;
import tz.co.kobatrust.reconciliation.infrastructure.persistence.ReconciliationCycleRepositoryImpl;

@Testcontainers
@DataR2dbcTest
@Import({ReconciliationCycleRepositoryImpl.class, NoOpEventPublisher.class})
public class ReconciliationCycleRepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15");

    @Autowired
    private ReconciliationCycleRepositoryImpl cycleRepository;

    @Test
    public void saveCycleAndRetrieveById() {
        UUID groupId = UUID.randomUUID();
        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            BigDecimal.valueOf(1_000_000),
            BigDecimal.valueOf(1_000_000)
        );

        StepVerifier.create(cycleRepository.save(cycle)
            .then(cycleRepository.findById(cycle.getId())))
            .assertNext(retrieved -> {
                assertTrue(retrieved.isPresent());
                assertEquals(groupId, retrieved.get().getGroupId());
                assertEquals(ReconciliationStatus.RESOLVED, retrieved.get().getStatus());
            })
            .verifyComplete();
    }

    @Test
    public void findLatestByGroupIdReturnsNewestCycle() {
        UUID groupId = UUID.randomUUID();
        ReconciliationCycle cycle1 = ReconciliationCycle.syncFromExternal(
            groupId,
            BigDecimal.valueOf(1_000_000),
            BigDecimal.valueOf(1_000_000)
        );

        // Small delay to ensure different timestamps
        ReconciliationCycle cycle2 = ReconciliationCycle.syncFromExternal(
            groupId,
            BigDecimal.valueOf(1_050_000),
            BigDecimal.valueOf(1_000_000)
        );

        StepVerifier.create(cycleRepository.save(cycle1)
            .then(cycleRepository.save(cycle2))
            .then(cycleRepository.findLatestByGroupId(groupId)))
            .assertNext(retrieved -> {
                assertTrue(retrieved.isPresent());
                // Should return cycle2 (more recent)
                assertEquals(cycle2.getId(), retrieved.get().getId());
            })
            .verifyComplete();
    }

    @Test
    public void findLatestByGroupIdReturnsEmptyWhenNoCycles() {
        UUID groupId = UUID.randomUUID();

        StepVerifier.create(cycleRepository.findLatestByGroupId(groupId))
            .assertNext(retrieved -> assertTrue(retrieved.isEmpty()))
            .verifyComplete();
    }

    @Test
    public void findByStatusBetweenDatesFiltersCorrectly() {
        UUID groupId = UUID.randomUUID();
        ReconciliationCycle resolvedCycle = ReconciliationCycle.syncFromExternal(
            groupId,
            BigDecimal.valueOf(1_000_000),
            BigDecimal.valueOf(1_000_000)
        );

        ReconciliationCycle unresolvedCycle = ReconciliationCycle.syncFromExternal(
            groupId,
            BigDecimal.valueOf(1_050_000),
            BigDecimal.valueOf(1_000_000)
        );

        StepVerifier.create(cycleRepository.save(resolvedCycle)
            .then(cycleRepository.save(unresolvedCycle))
            .then(cycleRepository.findByGroupIdAndStatusBetweenDates(
                groupId,
                ReconciliationStatus.RESOLVED,
                LocalDate.now().minusDays(1),
                LocalDate.now().plusDays(1)
            ).collectList()))
            .assertNext(cycles -> {
                assertEquals(1, cycles.size());
                assertEquals(ReconciliationStatus.RESOLVED, cycles.get(0).getStatus());
            })
            .verifyComplete();
    }

    @Test
    public void saveCyclePreservesAllFields() {
        UUID groupId = UUID.randomUUID();
        BigDecimal bookBalance = BigDecimal.valueOf(1_000_000);
        BigDecimal externalBalance = BigDecimal.valueOf(1_050_000);

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(groupId, externalBalance, bookBalance);
        cycle.resolveVariance("Test resolution");

        StepVerifier.create(cycleRepository.save(cycle)
            .then(cycleRepository.findById(cycle.getId())))
            .assertNext(retrieved -> {
                assertTrue(retrieved.isPresent());
                var retrieved_cycle = retrieved.get();
                assertEquals(groupId, retrieved_cycle.getGroupId());
                assertEquals(0, bookBalance.compareTo(retrieved_cycle.getBookBalance()));
                assertEquals(0, externalBalance.compareTo(retrieved_cycle.getExternalBalance()));
                assertEquals(ReconciliationStatus.RESOLVED, retrieved_cycle.getStatus());
                assertEquals("Test resolution", retrieved_cycle.getResolutionNotes());
                assertNotNull(retrieved_cycle.getResolvedAt());
            })
            .verifyComplete();
    }

    @Test
    public void multipleGroupsStoredSeparately() {
        UUID group1 = UUID.randomUUID();
        UUID group2 = UUID.randomUUID();

        ReconciliationCycle cycle1 = ReconciliationCycle.syncFromExternal(
            group1,
            BigDecimal.valueOf(1_000_000),
            BigDecimal.valueOf(1_000_000)
        );

        ReconciliationCycle cycle2 = ReconciliationCycle.syncFromExternal(
            group2,
            BigDecimal.valueOf(2_000_000),
            BigDecimal.valueOf(2_000_000)
        );

        StepVerifier.create(cycleRepository.save(cycle1)
            .then(cycleRepository.save(cycle2))
            .then(cycleRepository.findLatestByGroupId(group2)))
            .assertNext(retrieved -> {
                assertTrue(retrieved.isPresent());
                assertEquals(group2, retrieved.get().getGroupId());
            })
            .verifyComplete();
    }
}
