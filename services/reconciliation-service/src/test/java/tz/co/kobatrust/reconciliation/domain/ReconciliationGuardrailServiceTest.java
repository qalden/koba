package tz.co.kobatrust.reconciliation.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tz.co.kobatrust.reconciliation.domain.aggregate.ApprovedOverride;
import tz.co.kobatrust.reconciliation.domain.aggregate.ReconciliationCycle;
import tz.co.kobatrust.reconciliation.domain.repository.ApprovedOverrideRepository;
import tz.co.kobatrust.reconciliation.domain.repository.ReconciliationCycleRepository;
import tz.co.kobatrust.reconciliation.domain.service.NegativePoolException;
import tz.co.kobatrust.reconciliation.domain.service.ReconciliationGuardrailService;
import tz.co.kobatrust.reconciliation.domain.service.VarianceUnresolvedException;

public class ReconciliationGuardrailServiceTest {

    private static final UUID GROUP_ID = UUID.randomUUID();
    private static final UUID MEMBER_ID = UUID.randomUUID();

    @Test
    public void checkVarianceBlocksThrowsWhenVarianceUnresolved() {
        ReconciliationCycleRepository cycleRepository = Mockito.mock(ReconciliationCycleRepository.class);
        ReconciliationCycle unresolvedCycle = ReconciliationCycle.syncFromExternal(
            GROUP_ID,
            BigDecimal.valueOf(1_050_000),
            BigDecimal.valueOf(1_000_000)
        );
        Mockito.when(cycleRepository.findLatestByGroupId(GROUP_ID))
            .thenReturn(Mono.just(Optional.of(unresolvedCycle)));

        ReconciliationGuardrailService service = new ReconciliationGuardrailService();

        StepVerifier.create(service.checkVarianceBlocks(GROUP_ID, cycleRepository))
            .expectError(VarianceUnresolvedException.class)
            .verify();
    }

    @Test
    public void checkVarianceBlocksSucceedsWhenVarianceResolved() {
        ReconciliationCycleRepository cycleRepository = Mockito.mock(ReconciliationCycleRepository.class);
        ReconciliationCycle resolvedCycle = ReconciliationCycle.syncFromExternal(
            GROUP_ID,
            BigDecimal.valueOf(1_000_000),
            BigDecimal.valueOf(1_000_000)
        );
        Mockito.when(cycleRepository.findLatestByGroupId(GROUP_ID))
            .thenReturn(Mono.just(Optional.of(resolvedCycle)));

        ReconciliationGuardrailService service = new ReconciliationGuardrailService();

        StepVerifier.create(service.checkVarianceBlocks(GROUP_ID, cycleRepository))
            .expectComplete()
            .verify();
    }

    @Test
    public void checkVarianceBlocksSucceedsWhenNoCycleExists() {
        ReconciliationCycleRepository cycleRepository = Mockito.mock(ReconciliationCycleRepository.class);
        Mockito.when(cycleRepository.findLatestByGroupId(GROUP_ID))
            .thenReturn(Mono.just(Optional.empty()));

        ReconciliationGuardrailService service = new ReconciliationGuardrailService();

        StepVerifier.create(service.checkVarianceBlocks(GROUP_ID, cycleRepository))
            .expectComplete()
            .verify();
    }

    @Test
    public void findActiveOverrideReturnsEmptyWhenPoolRemainPositive() {
        ApprovedOverrideRepository overrideRepository = Mockito.mock(ApprovedOverrideRepository.class);
        BigDecimal poolBalance = BigDecimal.valueOf(500_000);
        BigDecimal disbursement = BigDecimal.valueOf(100_000);

        ReconciliationGuardrailService service = new ReconciliationGuardrailService();

        StepVerifier.create(service.findActiveOverrideIfNegativePoolAllowed(
            GROUP_ID,
            MEMBER_ID,
            disbursement,
            poolBalance,
            overrideRepository
        ))
            .assertNext(result -> assertTrue(result.isEmpty()))
            .verifyComplete();
    }

    @Test
    public void findActiveOverrideThrowsWhenWouldGoNegativeAndNoOverride() {
        ApprovedOverrideRepository overrideRepository = Mockito.mock(ApprovedOverrideRepository.class);
        Mockito.when(overrideRepository.findActiveByGroupIdAndMemberId(GROUP_ID, MEMBER_ID))
            .thenReturn(Flux.empty());

        BigDecimal poolBalance = BigDecimal.valueOf(50_000);
        BigDecimal disbursement = BigDecimal.valueOf(100_000);

        ReconciliationGuardrailService service = new ReconciliationGuardrailService();

        StepVerifier.create(service.findActiveOverrideIfNegativePoolAllowed(
            GROUP_ID,
            MEMBER_ID,
            disbursement,
            poolBalance,
            overrideRepository
        ))
            .expectError(NegativePoolException.class)
            .verify();
    }

    @Test
    public void findActiveOverrideReturnsOverrideWhenWouldGoNegativeButHasValidOverride() {
        ApprovedOverrideRepository overrideRepository = Mockito.mock(ApprovedOverrideRepository.class);
        ApprovedOverride override = ApprovedOverride.approveForMember(
            GROUP_ID,
            MEMBER_ID,
            BigDecimal.valueOf(200_000),
            LocalDateTime.now().plusHours(1),
            "treasurer@test.com",
            "Emergency"
        );

        Mockito.when(overrideRepository.findActiveByGroupIdAndMemberId(GROUP_ID, MEMBER_ID))
            .thenReturn(Flux.just(override));

        BigDecimal poolBalance = BigDecimal.valueOf(50_000);
        BigDecimal disbursement = BigDecimal.valueOf(100_000);

        ReconciliationGuardrailService service = new ReconciliationGuardrailService();

        // Service returns override without mutating it—application layer handles markUsed()
        StepVerifier.create(service.findActiveOverrideIfNegativePoolAllowed(
            GROUP_ID,
            MEMBER_ID,
            disbursement,
            poolBalance,
            overrideRepository
        ))
            .assertNext(result -> {
                assertTrue(result.isPresent());
                assertEquals(override.getId(), result.get().getId());
                // Override should NOT be marked USED (stateless service contract)
                assertNotEquals("USED", override.getStatus().name());
            })
            .verifyComplete();
    }

    @Test
    public void findActiveOverrideThrowsWhenDisbursementExceedsOverrideAmount() {
        ApprovedOverrideRepository overrideRepository = Mockito.mock(ApprovedOverrideRepository.class);
        ApprovedOverride override = ApprovedOverride.approveForMember(
            GROUP_ID,
            MEMBER_ID,
            BigDecimal.valueOf(50_000),
            LocalDateTime.now().plusHours(1),
            "treasurer@test.com",
            "Emergency"
        );
        Mockito.when(overrideRepository.findActiveByGroupIdAndMemberId(GROUP_ID, MEMBER_ID))
            .thenReturn(Flux.just(override));

        BigDecimal poolBalance = BigDecimal.valueOf(10_000);
        BigDecimal disbursement = BigDecimal.valueOf(100_000); // exceeds override amount

        ReconciliationGuardrailService service = new ReconciliationGuardrailService();

        StepVerifier.create(service.findActiveOverrideIfNegativePoolAllowed(
            GROUP_ID,
            MEMBER_ID,
            disbursement,
            poolBalance,
            overrideRepository
        ))
            .expectError(NegativePoolException.class)
            .verify();
    }

    @Test
    public void findActiveOverrideDoesNotMutateOverride() {
        ApprovedOverrideRepository overrideRepository = Mockito.mock(ApprovedOverrideRepository.class);
        ApprovedOverride override = ApprovedOverride.approveForMember(
            GROUP_ID,
            MEMBER_ID,
            BigDecimal.valueOf(150_000),
            LocalDateTime.now().plusHours(2),
            "treasurer@test.com",
            "Emergency"
        );

        Mockito.when(overrideRepository.findActiveByGroupIdAndMemberId(GROUP_ID, MEMBER_ID))
            .thenReturn(Flux.just(override));

        BigDecimal poolBalance = BigDecimal.valueOf(50_000);
        BigDecimal disbursement = BigDecimal.valueOf(100_000);

        ReconciliationGuardrailService service = new ReconciliationGuardrailService();

        // Service validates but does NOT call markUsed() (application layer responsibility)
        StepVerifier.create(service.findActiveOverrideIfNegativePoolAllowed(
            GROUP_ID,
            MEMBER_ID,
            disbursement,
            poolBalance,
            overrideRepository
        ))
            .assertNext(result -> {
                assertTrue(result.isPresent());
                // Override must remain ACTIVE (service is stateless)
                assertEquals("ACTIVE", override.getStatus().name());
            })
            .verifyComplete();
    }

    @Test
    public void checkVarianceBlocksMessageIncludesVarianceAmount() {
        ReconciliationCycleRepository cycleRepository = Mockito.mock(ReconciliationCycleRepository.class);
        ReconciliationCycle unresolvedCycle = ReconciliationCycle.syncFromExternal(
            GROUP_ID,
            BigDecimal.valueOf(1_310_000),
            BigDecimal.valueOf(1_000_000)
        );
        Mockito.when(cycleRepository.findLatestByGroupId(GROUP_ID))
            .thenReturn(Mono.just(Optional.of(unresolvedCycle)));

        ReconciliationGuardrailService service = new ReconciliationGuardrailService();

        StepVerifier.create(service.checkVarianceBlocks(GROUP_ID, cycleRepository))
            .expectErrorSatisfies(e -> {
                assertTrue(e.getMessage().contains("310000"));
                assertTrue(e instanceof VarianceUnresolvedException);
            })
            .verify();
    }
}
