package tz.co.kobatrust.reconciliation.api.controller;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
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

/**
 * REST Controller for reconciliation endpoints.
 *
 * All endpoints are reactive (Mono<T>) and follow a consistent pattern:
 * 1. Bind request DTOs to use cases
 * 2. Return response DTOs
 * 3. Handle errors via exception handlers (advice)
 *
 * Endpoints:
 * POST /api/reconciliation/sync — SyncExternalBalanceUseCase
 * POST /api/reconciliation/resolve — ResolveVarianceUseCase
 * GET /api/reconciliation/variance-block-status — CheckVarianceBlocksUseCase
 * POST /api/reconciliation/negative-pool-override — ApproveLoanDisbursementWithNegativePoolOverrideUseCase
 * POST /api/reconciliation/check-negative-pool — CheckNegativePoolAllowsUseCaseWithOverride
 * GET /api/reconciliation/status — GetReconciliationStatusUseCase
 */
@RestController
@RequestMapping("/api/reconciliation")
public class ReconciliationController {

    private final SyncExternalBalanceUseCase syncExternalBalanceUseCase;
    private final ResolveVarianceUseCase resolveVarianceUseCase;
    private final CheckVarianceBlocksUseCase checkVarianceBlocksUseCase;
    private final ApproveLoanDisbursementWithNegativePoolOverrideUseCase approveLoanDisbursementUseCase;
    private final CheckNegativePoolAllowsUseCaseWithOverride checkNegativePoolAllowsUseCase;
    private final GetReconciliationStatusUseCase getReconciliationStatusUseCase;

    public ReconciliationController(
        SyncExternalBalanceUseCase syncExternalBalanceUseCase,
        ResolveVarianceUseCase resolveVarianceUseCase,
        CheckVarianceBlocksUseCase checkVarianceBlocksUseCase,
        ApproveLoanDisbursementWithNegativePoolOverrideUseCase approveLoanDisbursementUseCase,
        CheckNegativePoolAllowsUseCaseWithOverride checkNegativePoolAllowsUseCase,
        GetReconciliationStatusUseCase getReconciliationStatusUseCase
    ) {
        this.syncExternalBalanceUseCase = syncExternalBalanceUseCase;
        this.resolveVarianceUseCase = resolveVarianceUseCase;
        this.checkVarianceBlocksUseCase = checkVarianceBlocksUseCase;
        this.approveLoanDisbursementUseCase = approveLoanDisbursementUseCase;
        this.checkNegativePoolAllowsUseCase = checkNegativePoolAllowsUseCase;
        this.getReconciliationStatusUseCase = getReconciliationStatusUseCase;
    }

    /**
     * POST /api/reconciliation/sync
     * Sync external balance from M-Koba and compute variance.
     */
    @PostMapping("/sync")
    public Mono<SyncExternalBalanceResponse> syncExternalBalance(
        @RequestBody SyncExternalBalanceRequest request,
        @RequestParam BigDecimal bookBalance
    ) {
        return syncExternalBalanceUseCase.execute(request, bookBalance);
    }

    /**
     * POST /api/reconciliation/resolve
     * Resolve variance by manual correction.
     */
    @PostMapping("/resolve")
    public Mono<ResolveVarianceResponse> resolveVariance(
        @RequestBody ResolveVarianceRequest request
    ) {
        return resolveVarianceUseCase.execute(request);
    }

    /**
     * GET /api/reconciliation/variance-block-status
     * Check if unresolved variance blocks operations.
     */
    @GetMapping("/variance-block-status")
    public Mono<CheckVarianceBlocksResponse> checkVarianceBlocks(
        @RequestParam UUID groupId
    ) {
        return checkVarianceBlocksUseCase.execute(new CheckVarianceBlocksRequest(groupId));
    }

    /**
     * POST /api/reconciliation/negative-pool-override
     * Approve a negative pool disbursement override.
     * Returns 201 Created when override is successfully created.
     */
    @PostMapping("/negative-pool-override")
    public Mono<ResponseEntity<ApproveOverrideResponse>> approveLoanDisbursementWithOverride(
        @RequestBody ApproveLoanDisbursementWithNegativePoolOverrideRequest request
    ) {
        return approveLoanDisbursementUseCase.execute(request)
            .map(response -> ResponseEntity.status(HttpStatus.CREATED).body(response));
    }

    /**
     * POST /api/reconciliation/check-negative-pool
     * Check if negative pool disbursement is allowed (with override mark-as-used).
     *
     * CRITICAL: This endpoint marks the override as USED if needed.
     */
    @PostMapping("/check-negative-pool")
    public Mono<CheckNegativePoolAllowsResponse> checkNegativePoolAllows(
        @RequestBody CheckNegativePoolAllowsRequest request
    ) {
        return checkNegativePoolAllowsUseCase.execute(request);
    }

    /**
     * GET /api/reconciliation/status
     * Retrieve current reconciliation status (cycle + active overrides).
     */
    @GetMapping("/status")
    public Mono<GetReconciliationStatusResponse> getReconciliationStatus(
        @RequestParam UUID groupId
    ) {
        return getReconciliationStatusUseCase.execute(new GetReconciliationStatusRequest(groupId));
    }
}
