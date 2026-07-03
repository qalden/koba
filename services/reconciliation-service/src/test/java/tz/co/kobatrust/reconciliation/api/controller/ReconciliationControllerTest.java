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
import tz.co.kobatrust.reconciliation.application.usecase.ApproveOverrideUseCase;
import tz.co.kobatrust.reconciliation.application.usecase.CheckNegativePoolAllowsUseCase;
import tz.co.kobatrust.reconciliation.application.usecase.CheckVarianceBlocksUseCase;
import tz.co.kobatrust.reconciliation.application.usecase.GetReconciliationStatusUseCase;
import tz.co.kobatrust.reconciliation.application.usecase.ResolveVarianceUseCase;
import tz.co.kobatrust.reconciliation.application.usecase.SyncExternalBalanceUseCase;

class ReconciliationControllerTest {

    private WebTestClient webTestClient;
    private SyncExternalBalanceUseCase syncExternalBalanceUseCase;
    private ResolveVarianceUseCase resolveVarianceUseCase;
    private CheckVarianceBlocksUseCase checkVarianceBlocksUseCase;
    private ApproveOverrideUseCase approveOverrideUseCase;
    private CheckNegativePoolAllowsUseCase checkNegativePoolAllowsUseCase;
    private GetReconciliationStatusUseCase getReconciliationStatusUseCase;

    @BeforeEach
    void setUp() {
        syncExternalBalanceUseCase = mock(SyncExternalBalanceUseCase.class);
        resolveVarianceUseCase = mock(ResolveVarianceUseCase.class);
        checkVarianceBlocksUseCase = mock(CheckVarianceBlocksUseCase.class);
        approveOverrideUseCase = mock(ApproveOverrideUseCase.class);
        checkNegativePoolAllowsUseCase = mock(CheckNegativePoolAllowsUseCase.class);
        getReconciliationStatusUseCase = mock(GetReconciliationStatusUseCase.class);

        ReconciliationController controller = new ReconciliationController(
            syncExternalBalanceUseCase,
            resolveVarianceUseCase,
            checkVarianceBlocksUseCase,
            approveOverrideUseCase,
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
            .uri("/api/reconciliation/sync?bookBalance={bookBalance}", bookBalance)
            .bodyValue(new SyncExternalBalanceRequest(groupId, externalBalance))
            .exchange()
            .expectStatus().isCreated()
            .expectBody(SyncExternalBalanceResponse.class)
            .returnResult();
    }

    @Test
    void testResolveVarianceEndpoint() {
        UUID groupId = UUID.randomUUID();

        ResolveVarianceResponse response = new ResolveVarianceResponse(
            groupId
        );

        when(resolveVarianceUseCase.execute(any()))
            .thenReturn(Mono.just(response));

        webTestClient.post()
            .uri("/api/reconciliation/resolve")
            .bodyValue(new ResolveVarianceRequest(groupId, "Manual override"))
            .exchange()
            .expectStatus().isOk()
            .expectBody(ResolveVarianceResponse.class)
            .returnResult();
    }

    @Test
    void testCheckVarianceBlocksEndpoint() {
        UUID groupId = UUID.randomUUID();

        CheckVarianceBlocksResponse response = new CheckVarianceBlocksResponse(
            false,
            "Variance is resolved"
        );

        when(checkVarianceBlocksUseCase.execute(any()))
            .thenReturn(Mono.just(response));

        webTestClient.get()
            .uri("/api/reconciliation/groups/{groupId}/variance-blocks", groupId)
            .exchange()
            .expectStatus().isOk()
            .expectBody(CheckVarianceBlocksResponse.class)
            .returnResult();
    }

    @Test
    void testApproveOverrideEndpoint() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        UUID overrideId = UUID.randomUUID();

        ApproveOverrideResponse response = new ApproveOverrideResponse(
            overrideId,
            groupId,
            memberId,
            BigDecimal.valueOf(50_000),
            LocalDateTime.now(),
            LocalDateTime.now().plusDays(1)
        );

        when(approveOverrideUseCase.execute(any()))
            .thenReturn(Mono.just(response));

        webTestClient.post()
            .uri("/api/reconciliation/override/approve")
            .bodyValue(new ApproveLoanDisbursementWithNegativePoolOverrideRequest(
                groupId,
                memberId,
                BigDecimal.valueOf(50_000),
                LocalDateTime.now().plusDays(1),
                "TREASURER",
                "Emergency override"
            ))
            .exchange()
            .expectStatus().isCreated()
            .expectBody(ApproveOverrideResponse.class)
            .returnResult();
    }

    @Test
    void testCheckNegativePoolAllowsEndpoint() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        BigDecimal amount = BigDecimal.valueOf(50_000);

        CheckNegativePoolAllowsResponse response = new CheckNegativePoolAllowsResponse(
            true,
            "Pool remains positive"
        );

        when(checkNegativePoolAllowsUseCase.execute(any()))
            .thenReturn(Mono.just(response));

        webTestClient.get()
            .uri("/api/reconciliation/groups/{groupId}/negative-pool-allowed?memberId={memberId}&amount={amount}",
                groupId, memberId, amount)
            .exchange()
            .expectStatus().isOk()
            .expectBody(CheckNegativePoolAllowsResponse.class)
            .returnResult();
    }

    @Test
    void testGetReconciliationStatusEndpoint() {
        UUID groupId = UUID.randomUUID();

        GetReconciliationStatusResponse response = new GetReconciliationStatusResponse(
            null,
            new ArrayList<>(),
            false
        );

        when(getReconciliationStatusUseCase.execute(any()))
            .thenReturn(Mono.just(response));

        webTestClient.get()
            .uri("/api/reconciliation/groups/{groupId}/status", groupId)
            .exchange()
            .expectStatus().isOk()
            .expectBody(GetReconciliationStatusResponse.class)
            .returnResult();
    }
}
