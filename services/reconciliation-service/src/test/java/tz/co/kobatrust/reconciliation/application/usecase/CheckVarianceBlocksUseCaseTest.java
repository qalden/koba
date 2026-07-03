package tz.co.kobatrust.reconciliation.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tz.co.kobatrust.reconciliation.application.dto.request.CheckVarianceBlocksRequest;
import tz.co.kobatrust.reconciliation.application.dto.response.CheckVarianceBlocksResponse;
import tz.co.kobatrust.reconciliation.domain.aggregate.ReconciliationCycle;
import tz.co.kobatrust.reconciliation.domain.repository.ReconciliationCycleRepository;
import tz.co.kobatrust.reconciliation.domain.service.ReconciliationGuardrailService;

class CheckVarianceBlocksUseCaseTest {

    private ReconciliationCycleRepository cycleRepository;
    private ReconciliationGuardrailService guardrailService;
    private CheckVarianceBlocksUseCase useCase;

    @BeforeEach
    void setUp() {
        cycleRepository = mock(ReconciliationCycleRepository.class);
        guardrailService = new ReconciliationGuardrailService();
        useCase = new CheckVarianceBlocksUseCase(guardrailService, cycleRepository);
    }

    @Test
    void testCheckVarianceBlocksWhenNoVariance() {
        UUID groupId = UUID.randomUUID();

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            BigDecimal.valueOf(100_000),
            BigDecimal.valueOf(100_000)
        );

        when(cycleRepository.findLatestByGroupId(groupId))
            .thenReturn(Mono.just(Optional.of(cycle)));

        CheckVarianceBlocksRequest request = new CheckVarianceBlocksRequest(groupId);

        StepVerifier.create(useCase.execute(request))
            .assertNext(response -> {
                assertFalse(response.isBlocked());
            })
            .verifyComplete();
    }

    @Test
    void testCheckVarianceBlocksWhenVarianceExists() {
        UUID groupId = UUID.randomUUID();

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            BigDecimal.valueOf(110_000),
            BigDecimal.valueOf(100_000)
        );

        when(cycleRepository.findLatestByGroupId(groupId))
            .thenReturn(Mono.just(Optional.of(cycle)));

        CheckVarianceBlocksRequest request = new CheckVarianceBlocksRequest(groupId);

        StepVerifier.create(useCase.execute(request))
            .assertNext(response -> {
                assertTrue(response.isBlocked());
                assertNotNull(response.reason());
            })
            .verifyComplete();
    }

    @Test
    void testCheckVarianceBlocksWhenNoCycleExists() {
        UUID groupId = UUID.randomUUID();

        when(cycleRepository.findLatestByGroupId(groupId))
            .thenReturn(Mono.just(Optional.empty()));

        CheckVarianceBlocksRequest request = new CheckVarianceBlocksRequest(groupId);

        StepVerifier.create(useCase.execute(request))
            .assertNext(response -> {
                assertFalse(response.isBlocked());
            })
            .verifyComplete();
    }

    @Test
    void testCheckVarianceBlocksResponseHasReason() {
        UUID groupId = UUID.randomUUID();

        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            groupId,
            BigDecimal.valueOf(100_000),
            BigDecimal.valueOf(100_000)
        );

        when(cycleRepository.findLatestByGroupId(groupId))
            .thenReturn(Mono.just(Optional.of(cycle)));

        CheckVarianceBlocksRequest request = new CheckVarianceBlocksRequest(groupId);

        StepVerifier.create(useCase.execute(request))
            .assertNext(response -> {
                assertFalse(response.isBlocked());
                assertNotNull(response.reason());
            })
            .verifyComplete();
    }
}
