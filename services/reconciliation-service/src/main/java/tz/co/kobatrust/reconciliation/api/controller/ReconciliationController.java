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
 * - POST /api/reconciliation/sync — SyncExternalBalanceUseCase
 * - POST /api/reconciliation/resolve — ResolveVarianceUseCase
 * - GET /api/reconciliation/variance-block-status — CheckVarianceBlocksUseCase
 * - POST /api/reconciliation/negative-pool-override — ApproveLoanDisbursementWithNegativePoolOverrideUseCase
 * - POST /api/reconciliation/check-negative-pool — CheckNegativePoolAllowsUseCaseWithOverride
 * - GET /api/reconciliation/status — GetReconciliationStatusUseCase
 */
@RestController
@RequestMapping("/api/reconciliation")
public final class ReconciliationController {

    /** Use case for syncing external balance. */
    private final SyncExternalBalanceUseCase syncExternalBalanceUseCase;

    /** Use case for resolving variance. */
    private final ResolveVarianceUseCase resolveVarianceUseCase;

    /** Use case for checking variance blocks. */
    private final CheckVarianceBlocksUseCase checkVarianceBlocksUseCase;

    /** Use case for approving loan disbursement with override. */
    private final ApproveLoanDisbursementWithNegativePoolOverrideUseCase
            approveLoanDisbursementUseCase;

    /** Use case for checking negative pool allowance. */
    private final CheckNegativePoolAllowsUseCaseWithOverride
            checkNegativePoolAllowsUseCase;

    /** Use case for getting reconciliation status. */
    private final GetReconciliationStatusUseCase getReconciliationStatusUseCase;

    /**
     * Constructs a new ReconciliationController with the required use cases.
     *
     * @param syncExternalBalanceUseCase the sync external balance use case
     * @param resolveVarianceUseCase the resolve variance use case
     * @param checkVarianceBlocksUseCase the check variance blocks use case
     * @param approveLoanDisbursementUseCase the approve loan disbursement
     *                                       use case
     * @param checkNegativePoolAllowsUseCase the check negative pool allows
     *                                       use case
     * @param getReconciliationStatusUseCase the get reconciliation status
     *                                       use case
     */
    public ReconciliationController(
            // CHECKSTYLE.OFF: HiddenField
            final SyncExternalBalanceUseCase syncExternalBalanceUseCase,
            final ResolveVarianceUseCase resolveVarianceUseCase,
            final CheckVarianceBlocksUseCase checkVarianceBlocksUseCase,
            final ApproveLoanDisbursementWithNegativePoolOverrideUseCase
                    approveLoanDisbursementUseCase,
            final CheckNegativePoolAllowsUseCaseWithOverride
                    checkNegativePoolAllowsUseCase,
            final GetReconciliationStatusUseCase getReconciliationStatusUseCase
            // CHECKSTYLE.ON: HiddenField
    ) {
        this.syncExternalBalanceUseCase = syncExternalBalanceUseCase;
        this.resolveVarianceUseCase = resolveVarianceUseCase;
        this.checkVarianceBlocksUseCase = checkVarianceBlocksUseCase;
        this.approveLoanDisbursementUseCase = approveLoanDisbursementUseCase;
        this.checkNegativePoolAllowsUseCase = checkNegativePoolAllowsUseCase;
        this.getReconciliationStatusUseCase = getReconciliationStatusUseCase;
    }

    /**
     * Sync external balance from M-Koba and compute variance.
     *
     * @param request the sync external balance request
     * @param bookBalance the book balance
     * @return a Mono with the sync external balance response
     */
    @PostMapping("/sync")
    public Mono<SyncExternalBalanceResponse> syncExternalBalance(
            @RequestBody final SyncExternalBalanceRequest request,
            @RequestParam final BigDecimal bookBalance
    ) {
        return syncExternalBalanceUseCase.execute(request, bookBalance);
    }

    /**
     * Resolve variance by manual correction.
     *
     * @param request the resolve variance request
     * @return a Mono with the resolve variance response
     */
    @PostMapping("/resolve")
    public Mono<ResolveVarianceResponse> resolveVariance(
            @RequestBody final ResolveVarianceRequest request
    ) {
        return resolveVarianceUseCase.execute(request);
    }

    /**
     * Check if unresolved variance blocks operations.
     *
     * @param groupId the group ID
     * @return a Mono with the check variance blocks response
     */
    @GetMapping("/variance-block-status")
    public Mono<CheckVarianceBlocksResponse> checkVarianceBlocks(
            @RequestParam final UUID groupId
    ) {
        return checkVarianceBlocksUseCase.execute(
                new CheckVarianceBlocksRequest(groupId)
        );
    }

    /**
     * Approve a negative pool disbursement override.
     * Returns 201 Created when override is successfully created.
     *
     * @param request the approve loan disbursement request
     * @return a Mono with the approve override response
     */
    @PostMapping("/negative-pool-override")
    // CHECKSTYLE.OFF: LineLength
    public Mono<ResponseEntity<ApproveOverrideResponse>>
            approveLoanDisbursementWithOverride(
            @RequestBody final ApproveLoanDisbursementWithNegativePoolOverrideRequest
                    request
    ) {
        // CHECKSTYLE.ON: LineLength
        return approveLoanDisbursementUseCase.execute(request)
            .map(response -> ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(response));
    }

    /**
     * Check if negative pool disbursement is allowed (with override mark-as-used).
     *
     * CRITICAL: This endpoint marks the override as USED if needed.
     *
     * @param request the check negative pool allows request
     * @return a Mono with the check negative pool allows response
     */
    @PostMapping("/check-negative-pool")
    public Mono<CheckNegativePoolAllowsResponse> checkNegativePoolAllows(
            @RequestBody final CheckNegativePoolAllowsRequest request
    ) {
        return checkNegativePoolAllowsUseCase.execute(request);
    }

    /**
     * Retrieve current reconciliation status (cycle + active overrides).
     *
     * @param groupId the group ID
     * @return a Mono with the reconciliation status response
     */
    @GetMapping("/status")
    public Mono<GetReconciliationStatusResponse> getReconciliationStatus(
            @RequestParam final UUID groupId
    ) {
        return getReconciliationStatusUseCase.execute(
                new GetReconciliationStatusRequest(groupId)
        );
    }
}
