package tz.co.kobatrust.reconciliation.api.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.reconciliation.application.dto.request.ApproveLoanDisbursementWithNegativePoolOverrideRequest;
import tz.co.kobatrust.reconciliation.application.dto.request.CheckNegativePoolAllowsRequest;
import tz.co.kobatrust.reconciliation.application.dto.request.CheckVarianceBlocksRequest;
import tz.co.kobatrust.reconciliation.application.dto.request.GetReconciliationStatusRequest;
import tz.co.kobatrust.reconciliation.application.dto.request.ResolveVarianceRequest;
import tz.co.kobatrust.reconciliation.application.dto.request.SyncExternalBalanceRequest;
import tz.co.kobatrust.reconciliation.application.dto.response.ApproveOverrideResponse;
import tz.co.kobatrust.reconciliation.application.dto.response.CheckNegativePoolAllowsResponse;
import tz.co.kobatrust.reconciliation.application.dto.response.CheckVarianceBlocksResponse;
import tz.co.kobatrust.reconciliation.application.dto.response.GetReconciliationStatusResponse;
import tz.co.kobatrust.reconciliation.application.dto.response.ResolveVarianceResponse;
import tz.co.kobatrust.reconciliation.application.dto.response.SyncExternalBalanceResponse;
import tz.co.kobatrust.reconciliation.application.usecase.ApproveLoanDisbursementWithNegativePoolOverrideUseCase;
import tz.co.kobatrust.reconciliation.application.usecase.CheckNegativePoolAllowsUseCaseWithOverride;
import tz.co.kobatrust.reconciliation.application.usecase.CheckVarianceBlocksUseCase;
import tz.co.kobatrust.reconciliation.application.usecase.GetReconciliationStatusUseCase;
import tz.co.kobatrust.reconciliation.application.usecase.ResolveVarianceUseCase;
import tz.co.kobatrust.reconciliation.application.usecase.SyncExternalBalanceUseCase;

class ReconciliationControllerTest {

    private WebTestClient webTestClient;
    private SyncExternalBalanceUseCase syncExternalBalanceUseCase;
    private ResolveVarianceUseCase resolveVarianceUseCase;
    private CheckVarianceBlocksUseCase checkVarianceBlocksUseCase;
    private ApproveLoanDisbursementWithNegativePoolOverrideUseCase approveLoanDisbursementUseCase;
    private CheckNegativePoolAllowsUseCaseWithOverride checkNegativePoolAllowsUseCase;
    private GetReconciliationStatusUseCase getReconciliationStatusUseCase;

    @BeforeEach
    void setUp() {
        syncExternalBalanceUseCase = mock(SyncExternalBalanceUseCase.class);
        resolveVarianceUseCase = mock(ResolveVarianceUseCase.class);
        checkVarianceBlocksUseCase = mock(CheckVarianceBlocksUseCase.class);
        approveLoanDisbursementUseCase = mock(ApproveLoanDisbursementWithNegativePoolOverrideUseCase.class);
        checkNegativePoolAllowsUseCase = mock(CheckNegativePoolAllowsUseCaseWithOverride.class);
        getReconciliationStatusUseCase = mock(GetReconciliationStatusUseCase.class);

        ReconciliationController controller = new ReconciliationController(
            syncExternalBalanceUseCase,
            resolveVarianceUseCase,
            checkVarianceBlocksUseCase,
            approveLoanDisbursementUseCase,
            checkNegativePoolAllowsUseCase,
            getReconciliationStatusUseCase
        );

        webTestClient = WebTestClient.bindToController(controller).build();
    }

    @Test
    void testSyncExternalBalanceEndpoint() {
        UUID groupId = UUID.randomUUID();
        BigDecimal externalBalance = BigDecimal.valueOf(100_000);
        BigDecimal bookBalance = BigDecimal.valueOf(100_000);

        SyncExternalBalanceResponse response = new SyncExternalBalanceResponse(
            groupId,
            BigDecimal.ZERO,
            "RESOLVED"
        );

        when(syncExternalBalanceUseCase.execute(any(), any()))
            .thenReturn(Mono.just(response));

        webTestClient.post()
            .uri("/api/reconciliation/sync?bookBalance=" + bookBalance)
            .bodyValue(new SyncExternalBalanceRequest(groupId, externalBalance))
            .exchange()
            .expectStatus().isOk();
    }

    @Test
    void testResolveVarianceEndpoint() {
        UUID groupId = UUID.randomUUID();

        ResolveVarianceResponse response = new ResolveVarianceResponse(
            groupId,
            "RESOLVED",
            LocalDateTime.now()
        );

        when(resolveVarianceUseCase.execute(any()))
            .thenReturn(Mono.just(response));

        webTestClient.post()
            .uri("/api/reconciliation/resolve")
            .bodyValue(new ResolveVarianceRequest(groupId, "Manual fix"))
            .exchange()
            .expectStatus().isOk();
    }

    @Test
    void testCheckVarianceBlocksEndpoint() {
        UUID groupId = UUID.randomUUID();

        CheckVarianceBlocksResponse response = new CheckVarianceBlocksResponse(true, LocalDateTime.now());

        when(checkVarianceBlocksUseCase.execute(any()))
            .thenReturn(Mono.just(response));

        webTestClient.get()
            .uri("/api/reconciliation/variance-block-status?groupId=" + groupId)
            .exchange()
            .expectStatus().isOk();
    }

    @Test
    void testApproveNegativePoolOverrideEndpoint() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        UUID overrideId = UUID.randomUUID();

        ApproveOverrideResponse response = new ApproveOverrideResponse(
            overrideId,
            "ACTIVE",
            LocalDateTime.now().plusDays(1)
        );

        when(approveLoanDisbursementUseCase.execute(any()))
            .thenReturn(Mono.just(response));

        webTestClient.post()
            .uri("/api/reconciliation/negative-pool-override")
            .bodyValue(new ApproveLoanDisbursementWithNegativePoolOverrideRequest(
                groupId,
                memberId,
                BigDecimal.valueOf(50_000),
                LocalDateTime.now().plusDays(1),
                "TREASURER",
                "Emergency"
            ))
            .exchange()
            .expectStatus().isCreated();
    }

    @Test
    void testCheckNegativePoolAllowsEndpoint() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        CheckNegativePoolAllowsResponse response = new CheckNegativePoolAllowsResponse(
            true,
            false,
            null
        );

        when(checkNegativePoolAllowsUseCase.execute(any()))
            .thenReturn(Mono.just(response));

        webTestClient.post()
            .uri("/api/reconciliation/check-negative-pool")
            .bodyValue(new CheckNegativePoolAllowsRequest(
                groupId,
                memberId,
                BigDecimal.valueOf(50_000),
                BigDecimal.valueOf(100_000)
            ))
            .exchange()
            .expectStatus().isOk();
    }

    @Test
    void testGetReconciliationStatusEndpoint() {
        UUID groupId = UUID.randomUUID();

        GetReconciliationStatusResponse response = new GetReconciliationStatusResponse(
            groupId,
            null,
            new ArrayList<>()
        );

        when(getReconciliationStatusUseCase.execute(any()))
            .thenReturn(Mono.just(response));

        webTestClient.get()
            .uri("/api/reconciliation/status?groupId=" + groupId)
            .exchange()
            .expectStatus().isOk();
    }
}
