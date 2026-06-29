package tz.co.kobatrust.reconciliation.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tz.co.kobatrust.reconciliation.application.dto.request.CheckNegativePoolAllowsRequest;
import tz.co.kobatrust.reconciliation.application.dto.response.CheckNegativePoolAllowsResponse;
import tz.co.kobatrust.reconciliation.domain.aggregate.ApprovedOverride;
import tz.co.kobatrust.reconciliation.domain.repository.ApprovedOverrideRepository;
import tz.co.kobatrust.reconciliation.domain.service.NegativePoolException;
import tz.co.kobatrust.reconciliation.domain.service.ReconciliationGuardrailService;
import tz.co.kobatrust.reconciliation.domain.value.OverrideStatus;

class CheckNegativePoolAllowsUseCaseWithOverrideTest {

    private ApprovedOverrideRepository overrideRepository;
    private ReconciliationGuardrailService guardrailService;
    private CheckNegativePoolAllowsUseCaseWithOverride useCase;

    @BeforeEach
    void setUp() {
        overrideRepository = mock(ApprovedOverrideRepository.class);
        guardrailService = new ReconciliationGuardrailService();
        useCase = new CheckNegativePoolAllowsUseCaseWithOverride(guardrailService, overrideRepository);
    }

    @Test
    void testCheckNegativePoolAllowsWhenPoolRemainsPositive() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        BigDecimal currentPoolBalance = BigDecimal.valueOf(100_000);
        BigDecimal proposedDisbursement = BigDecimal.valueOf(50_000);

        CheckNegativePoolAllowsRequest request = new CheckNegativePoolAllowsRequest(
            groupId,
            memberId,
            proposedDisbursement,
            currentPoolBalance
        );

        StepVerifier.create(useCase.execute(request))
            .assertNext(response -> {
                assertTrue(response.allowed());
                assertFalse(response.overrideUsed());
            })
            .verifyComplete();
    }

    @Test
    void testCheckNegativePoolAllowsWithValidOverride() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        BigDecimal currentPoolBalance = BigDecimal.valueOf(30_000);
        BigDecimal proposedDisbursement = BigDecimal.valueOf(50_000);

        ApprovedOverride override = ApprovedOverride.approveForMember(
            groupId,
            memberId,
            proposedDisbursement,
            LocalDateTime.now().plusDays(1),
            "TREASURER",
            "Approved override"
        );

        when(overrideRepository.findActiveByGroupIdAndMemberId(groupId, memberId))
            .thenReturn(Flux.just(override));
        when(overrideRepository.save(any())).thenReturn(Mono.empty());

        CheckNegativePoolAllowsRequest request = new CheckNegativePoolAllowsRequest(
            groupId,
            memberId,
            proposedDisbursement,
            currentPoolBalance
        );

        StepVerifier.create(useCase.execute(request))
            .assertNext(response -> {
                assertTrue(response.allowed());
                assertTrue(response.overrideUsed());
                assertNotNull(response.overrideId());
                assertEquals(override.getId(), response.overrideId());
            })
            .verifyComplete();

        verify(overrideRepository, times(1)).save(any());
    }

    @Test
    void testCheckNegativePoolAllowsWithOverrideMarksAsUsed() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        BigDecimal currentPoolBalance = BigDecimal.valueOf(20_000);
        BigDecimal proposedDisbursement = BigDecimal.valueOf(50_000);

        ApprovedOverride override = ApprovedOverride.approveForMember(
            groupId,
            memberId,
            proposedDisbursement,
            LocalDateTime.now().plusDays(1),
            "TREASURER",
            "Override"
        );

        when(overrideRepository.findActiveByGroupIdAndMemberId(groupId, memberId))
            .thenReturn(Flux.just(override));
        when(overrideRepository.save(any())).thenReturn(Mono.empty());

        CheckNegativePoolAllowsRequest request = new CheckNegativePoolAllowsRequest(
            groupId,
            memberId,
            proposedDisbursement,
            currentPoolBalance
        );

        StepVerifier.create(useCase.execute(request))
            .assertNext(response -> assertTrue(response.overrideUsed()))
            .verifyComplete();

        ArgumentCaptor<ApprovedOverride> captor = ArgumentCaptor.forClass(ApprovedOverride.class);
        verify(overrideRepository).save(captor.capture());

        ApprovedOverride savedOverride = captor.getValue();
        assertEquals(OverrideStatus.USED, savedOverride.getStatus());
    }

    @Test
    void testCheckNegativePoolAllowsRejectsWithInsufficientOverride() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        BigDecimal currentPoolBalance = BigDecimal.valueOf(20_000);
        BigDecimal proposedDisbursement = BigDecimal.valueOf(50_000);

        ApprovedOverride override = ApprovedOverride.approveForMember(
            groupId,
            memberId,
            BigDecimal.valueOf(25_000),
            LocalDateTime.now().plusDays(1),
            "TREASURER",
            "Insufficient"
        );

        when(overrideRepository.findActiveByGroupIdAndMemberId(groupId, memberId))
            .thenReturn(Flux.just(override));

        CheckNegativePoolAllowsRequest request = new CheckNegativePoolAllowsRequest(
            groupId,
            memberId,
            proposedDisbursement,
            currentPoolBalance
        );

        StepVerifier.create(useCase.execute(request))
            .expectError(NegativePoolException.class)
            .verify();
    }

    @Test
    void testCheckNegativePoolAllowsRejectsWithoutOverride() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        BigDecimal currentPoolBalance = BigDecimal.valueOf(20_000);
        BigDecimal proposedDisbursement = BigDecimal.valueOf(50_000);

        when(overrideRepository.findActiveByGroupIdAndMemberId(groupId, memberId))
            .thenReturn(Flux.empty());

        CheckNegativePoolAllowsRequest request = new CheckNegativePoolAllowsRequest(
            groupId,
            memberId,
            proposedDisbursement,
            currentPoolBalance
        );

        StepVerifier.create(useCase.execute(request))
            .expectError(NegativePoolException.class)
            .verify();
    }
}
