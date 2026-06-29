package tz.co.kobatrust.reconciliation.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tz.co.kobatrust.reconciliation.application.dto.request.SyncExternalBalanceRequest;
import tz.co.kobatrust.reconciliation.application.dto.response.SyncExternalBalanceResponse;
import tz.co.kobatrust.reconciliation.domain.aggregate.ReconciliationCycle;
import tz.co.kobatrust.reconciliation.domain.repository.ReconciliationCycleRepository;
import tz.co.kobatrust.reconciliation.domain.value.ReconciliationStatus;

class SyncExternalBalanceUseCaseTest {

    private ReconciliationCycleRepository cycleRepository;
    private SyncExternalBalanceUseCase useCase;

    @BeforeEach
    void setUp() {
        cycleRepository = mock(ReconciliationCycleRepository.class);
        useCase = new SyncExternalBalanceUseCase(cycleRepository);
    }

    @Test
    void testSyncExternalBalanceWithZeroVariance() {
        UUID groupId = UUID.randomUUID();
        BigDecimal externalBalance = BigDecimal.valueOf(100_000);
        BigDecimal bookBalance = BigDecimal.valueOf(100_000);

        SyncExternalBalanceRequest request = new SyncExternalBalanceRequest(groupId, externalBalance);

        when(cycleRepository.save(any())).thenReturn(Mono.empty());

        StepVerifier.create(useCase.execute(request, bookBalance))
            .assertNext(response -> {
                assertNotNull(response);
                assertEquals(groupId, response.groupId());
                assertEquals(BigDecimal.ZERO, response.variance());
                assertEquals("RESOLVED", response.status());
            })
            .verifyComplete();

        verify(cycleRepository, times(1)).save(any());
    }

    @Test
    void testSyncExternalBalanceWithPositiveVariance() {
        UUID groupId = UUID.randomUUID();
        BigDecimal externalBalance = BigDecimal.valueOf(150_000);
        BigDecimal bookBalance = BigDecimal.valueOf(100_000);

        SyncExternalBalanceRequest request = new SyncExternalBalanceRequest(groupId, externalBalance);

        when(cycleRepository.save(any())).thenReturn(Mono.empty());

        StepVerifier.create(useCase.execute(request, bookBalance))
            .assertNext(response -> {
                assertNotNull(response);
                assertEquals(groupId, response.groupId());
                assertEquals(BigDecimal.valueOf(50_000), response.variance());
                assertEquals("PENDING", response.status());
            })
            .verifyComplete();

        verify(cycleRepository, times(1)).save(any());
    }

    @Test
    void testSyncExternalBalanceWithNegativeVariance() {
        UUID groupId = UUID.randomUUID();
        BigDecimal externalBalance = BigDecimal.valueOf(80_000);
        BigDecimal bookBalance = BigDecimal.valueOf(100_000);

        SyncExternalBalanceRequest request = new SyncExternalBalanceRequest(groupId, externalBalance);

        when(cycleRepository.save(any())).thenReturn(Mono.empty());

        StepVerifier.create(useCase.execute(request, bookBalance))
            .assertNext(response -> {
                assertNotNull(response);
                assertEquals(groupId, response.groupId());
                assertEquals(BigDecimal.valueOf(-20_000), response.variance());
                assertEquals("PENDING", response.status());
            })
            .verifyComplete();

        ArgumentCaptor<ReconciliationCycle> captor = ArgumentCaptor.forClass(ReconciliationCycle.class);
        verify(cycleRepository, times(1)).save(captor.capture());

        ReconciliationCycle savedCycle = captor.getValue();
        assertEquals(groupId, savedCycle.getGroupId());
        assertEquals(bookBalance, savedCycle.getBookBalance());
        assertEquals(externalBalance, savedCycle.getExternalBalance());
    }

    @Test
    void testSyncExternalBalancePersistsEvent() {
        UUID groupId = UUID.randomUUID();
        BigDecimal externalBalance = BigDecimal.valueOf(110_000);
        BigDecimal bookBalance = BigDecimal.valueOf(100_000);

        SyncExternalBalanceRequest request = new SyncExternalBalanceRequest(groupId, externalBalance);

        when(cycleRepository.save(any())).thenReturn(Mono.empty());

        StepVerifier.create(useCase.execute(request, bookBalance))
            .assertNext(response -> {
                assertNotNull(response);
            })
            .verifyComplete();

        ArgumentCaptor<ReconciliationCycle> captor = ArgumentCaptor.forClass(ReconciliationCycle.class);
        verify(cycleRepository).save(captor.capture());

        ReconciliationCycle savedCycle = captor.getValue();
        assertEquals(1, savedCycle.getDomainEvents().size());
    }
}
