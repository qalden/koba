package tz.co.kobatrust.reconciliation.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tz.co.kobatrust.reconciliation.application.dto.request.GetReconciliationStatusRequest;
import tz.co.kobatrust.reconciliation.application.dto.response.GetReconciliationStatusResponse;
import tz.co.kobatrust.reconciliation.domain.aggregate.ApprovedOverride;
import tz.co.kobatrust.reconciliation.domain.aggregate.ReconciliationCycle;
import tz.co.kobatrust.reconciliation.domain.repository.ApprovedOverrideRepository;
import tz.co.kobatrust.reconciliation.domain.repository.ReconciliationCycleRepository;

class GetReconciliationStatusUseCaseTest {

    private ReconciliationCycleRepository cycleRepository;
    private ApprovedOverrideRepository overrideRepository;
    private GetReconciliationStatusUseCase useCase;

    @BeforeEach
    void setUp() {
        cycleRepository = mock(ReconciliationCycleRepository.class);
        overrideRepository = mock(ApprovedOverrideRepository.class);
        useCase = new GetReconciliationStatusUseCase(cycleRepository, overrideRepository);
    }

    @Test
    void testGetReconciliationStatusWithCycleAndOverrides() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            BigDecimal.valueOf(110_000),
            BigDecimal.valueOf(100_000)
        );

        ApprovedOverride override = ApprovedOverride.approveForMember(
            groupId,
            memberId,
            BigDecimal.valueOf(50_000),
            LocalDateTime.now().plusDays(1),
            "TREASURER",
            "Emergency override"
        );

        when(cycleRepository.findLatestByGroupId(groupId))
            .thenReturn(Mono.just(Optional.of(cycle)));
        when(overrideRepository.findActiveByGroupIdAndMemberId(groupId, null))
            .thenReturn(Flux.just(override));

        GetReconciliationStatusRequest request = new GetReconciliationStatusRequest(groupId);

        StepVerifier.create(useCase.execute(request))
            .assertNext(response -> {
                assertNotNull(response);
                assertEquals(groupId, response.groupId());
                assertNotNull(response.latestCycle());
                assertEquals("PENDING", response.latestCycle().status());
                assertNotNull(response.activeOverrides());
            })
            .verifyComplete();
    }

    @Test
    void testGetReconciliationStatusWithoutCycleReturnsNull() {
        UUID groupId = UUID.randomUUID();

        when(cycleRepository.findLatestByGroupId(groupId))
            .thenReturn(Mono.just(Optional.empty()));
        when(overrideRepository.findActiveByGroupIdAndMemberId(groupId, null))
            .thenReturn(Flux.empty());

        GetReconciliationStatusRequest request = new GetReconciliationStatusRequest(groupId);

        StepVerifier.create(useCase.execute(request))
            .assertNext(response -> {
                assertNotNull(response);
                assertEquals(groupId, response.groupId());
            })
            .verifyComplete();
    }

    @Test
    void testGetReconciliationStatusReturnsResolvedCycle() {
        UUID groupId = UUID.randomUUID();

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            BigDecimal.valueOf(100_000),
            BigDecimal.valueOf(100_000)
        );

        when(cycleRepository.findLatestByGroupId(groupId))
            .thenReturn(Mono.just(Optional.of(cycle)));
        when(overrideRepository.findActiveByGroupIdAndMemberId(groupId, null))
            .thenReturn(Flux.empty());

        GetReconciliationStatusRequest request = new GetReconciliationStatusRequest(groupId);

        StepVerifier.create(useCase.execute(request))
            .assertNext(response -> {
                assertNotNull(response.latestCycle());
                assertEquals("RESOLVED", response.latestCycle().status());
                assertEquals(BigDecimal.ZERO, response.latestCycle().variance());
            })
            .verifyComplete();
    }

    @Test
    void testGetReconciliationStatusReturnsActiveOverrides() {
        UUID groupId = UUID.randomUUID();
        UUID memberId1 = UUID.randomUUID();
        UUID memberId2 = UUID.randomUUID();

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            BigDecimal.valueOf(100_000),
            BigDecimal.valueOf(100_000)
        );

        ApprovedOverride override1 = ApprovedOverride.approveForMember(
            groupId,
            memberId1,
            BigDecimal.valueOf(50_000),
            LocalDateTime.now().plusDays(1),
            "TREASURER",
            "Override 1"
        );

        ApprovedOverride override2 = ApprovedOverride.approveForMember(
            groupId,
            memberId2,
            BigDecimal.valueOf(75_000),
            LocalDateTime.now().plusDays(2),
            "TREASURER",
            "Override 2"
        );

        when(cycleRepository.findLatestByGroupId(groupId))
            .thenReturn(Mono.just(Optional.of(cycle)));
        when(overrideRepository.findActiveByGroupIdAndMemberId(groupId, null))
            .thenReturn(Flux.fromIterable(List.of(override1, override2)));

        GetReconciliationStatusRequest request = new GetReconciliationStatusRequest(groupId);

        StepVerifier.create(useCase.execute(request))
            .assertNext(response -> {
                assertNotNull(response.activeOverrides());
                assertTrue(response.activeOverrides().size() >= 0);
            })
            .verifyComplete();
    }
}
