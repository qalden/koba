package tz.co.kobatrust.reconciliation.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tz.co.kobatrust.reconciliation.application.dto.request.ApproveLoanDisbursementWithNegativePoolOverrideRequest;
import tz.co.kobatrust.reconciliation.application.dto.response.ApproveOverrideResponse;
import tz.co.kobatrust.reconciliation.domain.aggregate.ApprovedOverride;
import tz.co.kobatrust.reconciliation.domain.repository.ApprovedOverrideRepository;
import tz.co.kobatrust.reconciliation.domain.value.OverrideStatus;

class ApproveLoanDisbursementWithNegativePoolOverrideUseCaseTest {

    private ApprovedOverrideRepository overrideRepository;
    private ApproveLoanDisbursementWithNegativePoolOverrideUseCase useCase;

    @BeforeEach
    void setUp() {
        overrideRepository = mock(ApprovedOverrideRepository.class);
        useCase = new ApproveLoanDisbursementWithNegativePoolOverrideUseCase(overrideRepository);
    }

    @Test
    void testApproveOverrideSuccessfully() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        BigDecimal amount = BigDecimal.valueOf(50_000);
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(1);
        String approvedBy = "TREASURER_ID";
        String reason = "Emergency loan";

        ApproveLoanDisbursementWithNegativePoolOverrideRequest request =
            new ApproveLoanDisbursementWithNegativePoolOverrideRequest(
                groupId,
                memberId,
                amount,
                expiresAt,
                approvedBy,
                reason
            );

        when(overrideRepository.save(any())).thenReturn(Mono.empty());

        StepVerifier.create(useCase.execute(request))
            .assertNext(response -> {
                assertNotNull(response);
                assertNotNull(response.overrideId());
                assertEquals("ACTIVE", response.status());
                assertEquals(expiresAt, response.expiresAt());
            })
            .verifyComplete();

        verify(overrideRepository, times(1)).save(any());
    }

    @Test
    void testApproveOverridePersistsEvent() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        BigDecimal amount = BigDecimal.valueOf(100_000);
        LocalDateTime expiresAt = LocalDateTime.now().plusHours(12);
        String approvedBy = "TREASURER";
        String reason = "Approved override";

        ApproveLoanDisbursementWithNegativePoolOverrideRequest request =
            new ApproveLoanDisbursementWithNegativePoolOverrideRequest(
                groupId,
                memberId,
                amount,
                expiresAt,
                approvedBy,
                reason
            );

        when(overrideRepository.save(any())).thenReturn(Mono.empty());

        StepVerifier.create(useCase.execute(request))
            .assertNext(response -> assertNotNull(response))
            .verifyComplete();

        ArgumentCaptor<ApprovedOverride> captor = ArgumentCaptor.forClass(ApprovedOverride.class);
        verify(overrideRepository).save(captor.capture());

        ApprovedOverride savedOverride = captor.getValue();
        assertEquals(groupId, savedOverride.getGroupId());
        assertEquals(memberId, savedOverride.getMemberId());
        assertEquals(amount, savedOverride.getDisbursementAmount());
        assertEquals(OverrideStatus.ACTIVE, savedOverride.getStatus());
        assertEquals(1, savedOverride.getDomainEvents().size());
    }

    @Test
    void testApproveOverrideWithInvalidAmountThrows() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        BigDecimal amount = BigDecimal.valueOf(-1_000);
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(1);

        ApproveLoanDisbursementWithNegativePoolOverrideRequest request =
            new ApproveLoanDisbursementWithNegativePoolOverrideRequest(
                groupId,
                memberId,
                amount,
                expiresAt,
                "TREASURER",
                "Invalid"
            );

        StepVerifier.create(useCase.execute(request))
            .verifyError(IllegalArgumentException.class);
    }

    @Test
    void testApproveOverrideWithPastExpiryThrows() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        BigDecimal amount = BigDecimal.valueOf(50_000);
        LocalDateTime expiresAt = LocalDateTime.now().minusHours(1);

        ApproveLoanDisbursementWithNegativePoolOverrideRequest request =
            new ApproveLoanDisbursementWithNegativePoolOverrideRequest(
                groupId,
                memberId,
                amount,
                expiresAt,
                "TREASURER",
                "Past expiry"
            );

        StepVerifier.create(useCase.execute(request))
            .verifyError(IllegalArgumentException.class);
    }
}
