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
import tz.co.kobatrust.reconciliation.domain.service.ReconciliationGuardrailService;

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
            .expectError(ReconciliationGuardrailService.VarianceUnresolvedException.class)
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
    public void checkNegativePoolAllowsSucceedsWhenPoolRemainPositive() {
        ApprovedOverrideRepository overrideRepository = Mockito.mock(ApprovedOverrideRepository.class);
        BigDecimal poolBalance = BigDecimal.valueOf(500_000);
        BigDecimal disbursement = BigDecimal.valueOf(100_000);

        ReconciliationGuardrailService service = new ReconciliationGuardrailService();

        StepVerifier.create(service.checkNegativePoolAllows(
            GROUP_ID,
            MEMBER_ID,
            disbursement,
            poolBalance,
            overrideRepository
        ))
            .expectComplete()
            .verify();
    }

    @Test
    public void checkNegativePoolAllowsThrowsWhenWouldGoNegativeAndNoOverride() {
        ApprovedOverrideRepository overrideRepository = Mockito.mock(ApprovedOverrideRepository.class);
        Mockito.when(overrideRepository.findActiveByGroupIdAndMemberId(GROUP_ID, MEMBER_ID))
            .thenReturn(Flux.empty());

        BigDecimal poolBalance = BigDecimal.valueOf(50_000);
        BigDecimal disbursement = BigDecimal.valueOf(100_000);

        ReconciliationGuardrailService service = new ReconciliationGuardrailService();

        StepVerifier.create(service.checkNegativePoolAllows(
            GROUP_ID,
            MEMBER_ID,
            disbursement,
            poolBalance,
            overrideRepository
        ))
            .expectError(ReconciliationGuardrailService.NegativePoolException.class)
            .verify();
    }

    @Test
    public void checkNegativePoolAllowsConsumesOverrideWhenWouldGoNegativeButHasOverride() {
        ApprovedOverrideRepository overrideRepository = Mockito.mock(ApprovedOverrideRepository.class);
        ApprovedOverride override = ApprovedOverride.approveForMember(
            GROUP_ID,
            MEMBER_ID,
            BigDecimal.valueOf(200_000),
            LocalDateTime.now().plusHours(1),
            "treasurer@test.com",
            "Emergency"
        );

        // Mock repository to return the override
        Mockito.when(overrideRepository.findActiveByGroupIdAndMemberId(GROUP_ID, MEMBER_ID))
            .thenReturn(Flux.just(override));

        BigDecimal poolBalance = BigDecimal.valueOf(50_000);
        BigDecimal disbursement = BigDecimal.valueOf(100_000);

        ReconciliationGuardrailService service = new ReconciliationGuardrailService();

        // Should complete successfully since override covers the disbursement
        StepVerifier.create(service.checkNegativePoolAllows(
            GROUP_ID,
            MEMBER_ID,
            disbursement,
            poolBalance,
            overrideRepository
        ))
            .expectComplete()
            .verify();
    }

    @Test
    public void checkNegativePoolAllowsThrowsWhenDisbursementExceedsOverrideAmount() {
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

        StepVerifier.create(service.checkNegativePoolAllows(
            GROUP_ID,
            MEMBER_ID,
            disbursement,
            poolBalance,
            overrideRepository
        ))
            .expectError(ReconciliationGuardrailService.NegativePoolException.class)
            .verify();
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
                assertTrue(e instanceof ReconciliationGuardrailService.VarianceUnresolvedException);
            })
            .verify();
    }
}
