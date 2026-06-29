package tz.co.kobatrust.reconciliation.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tz.co.kobatrust.reconciliation.application.dto.request.ResolveVarianceRequest;
import tz.co.kobatrust.reconciliation.application.dto.response.ResolveVarianceResponse;
import tz.co.kobatrust.reconciliation.domain.aggregate.ReconciliationCycle;
import tz.co.kobatrust.reconciliation.domain.repository.ReconciliationCycleRepository;
import tz.co.kobatrust.reconciliation.domain.value.ReconciliationStatus;

class ResolveVarianceUseCaseTest {

    private ReconciliationCycleRepository cycleRepository;
    private ResolveVarianceUseCase useCase;

    @BeforeEach
    void setUp() {
        cycleRepository = mock(ReconciliationCycleRepository.class);
        useCase = new ResolveVarianceUseCase(cycleRepository);
    }

    @Test
    void testResolveVarianceSuccessfully() {
        UUID groupId = UUID.randomUUID();
        String resolutionNotes = "Manual adjustment applied";

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            BigDecimal.valueOf(110_000),
            BigDecimal.valueOf(100_000)
        );

        when(cycleRepository.findLatestByGroupId(groupId))
            .thenReturn(Mono.just(Optional.of(cycle)));
        when(cycleRepository.save(any())).thenReturn(Mono.empty());

        ResolveVarianceRequest request = new ResolveVarianceRequest(groupId, resolutionNotes);

        StepVerifier.create(useCase.execute(request))
            .assertNext(response -> {
                assertNotNull(response);
                assertEquals(groupId, response.groupId());
                assertEquals("RESOLVED", response.status());
                assertNotNull(response.resolvedAt());
            })
            .verifyComplete();

        verify(cycleRepository, times(1)).findLatestByGroupId(groupId);
        verify(cycleRepository, times(1)).save(any());
    }

    @Test
    void testResolveVariancePersistsEvent() {
        UUID groupId = UUID.randomUUID();
        String resolutionNotes = "Manual fix";

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            BigDecimal.valueOf(120_000),
            BigDecimal.valueOf(100_000)
        );

        when(cycleRepository.findLatestByGroupId(groupId))
            .thenReturn(Mono.just(Optional.of(cycle)));
        when(cycleRepository.save(any())).thenReturn(Mono.empty());

        ResolveVarianceRequest request = new ResolveVarianceRequest(groupId, resolutionNotes);

        StepVerifier.create(useCase.execute(request))
            .assertNext(response -> assertNotNull(response))
            .verifyComplete();

        ArgumentCaptor<ReconciliationCycle> captor = ArgumentCaptor.forClass(ReconciliationCycle.class);
        verify(cycleRepository).save(captor.capture());

        ReconciliationCycle savedCycle = captor.getValue();
        assertEquals(ReconciliationStatus.RESOLVED, savedCycle.getStatus());
        assertEquals(resolutionNotes, savedCycle.getResolutionNotes());
        assertEquals(2, savedCycle.getDomainEvents().size());
    }

    @Test
    void testResolveVarianceThrowsWhenNoCycleExists() {
        UUID groupId = UUID.randomUUID();

        when(cycleRepository.findLatestByGroupId(groupId))
            .thenReturn(Mono.just(Optional.empty()));

        ResolveVarianceRequest request = new ResolveVarianceRequest(groupId, "Some notes");

        StepVerifier.create(useCase.execute(request))
            .expectError(IllegalArgumentException.class)
            .verify();
    }

    @Test
    void testResolveVarianceThrowsWhenAlreadyResolved() {
        UUID groupId = UUID.randomUUID();

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            BigDecimal.valueOf(100_000),
            BigDecimal.valueOf(100_000)
        );

        when(cycleRepository.findLatestByGroupId(groupId))
            .thenReturn(Mono.just(Optional.of(cycle)));

        ResolveVarianceRequest request = new ResolveVarianceRequest(groupId, "Already resolved");

        StepVerifier.create(useCase.execute(request))
            .expectError()
            .verify();
    }
}
