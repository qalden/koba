package tz.co.kobatrust.reconciliation.api.controller;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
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
import tz.co.kobatrust.reconciliation.application.usecase.ApproveOverrideUseCase;
import tz.co.kobatrust.reconciliation.application.usecase.CheckNegativePoolAllowsUseCase;
import tz.co.kobatrust.reconciliation.application.usecase.CheckVarianceBlocksUseCase;
import tz.co.kobatrust.reconciliation.application.usecase.GetReconciliationStatusUseCase;
import tz.co.kobatrust.reconciliation.application.usecase.ResolveVarianceUseCase;
import tz.co.kobatrust.reconciliation.application.usecase.SyncExternalBalanceUseCase;

// CHECKSTYLE.OFF: HiddenField
/**
 * REST Controller for reconciliation endpoints.
 *
 * All endpoints are reactive (Mono<T>) and follow a consistent pattern:
 * 1. Bind request DTOs to use cases
 * 2. Return response DTOs
 * 3. Handle errors via exception handlers (advice)
 *
 * Endpoints:
 * - POST /api/reconciliation/sync (201 CREATED)
 * - POST /api/reconciliation/resolve (200 OK)
 * - GET /api/reconciliation/groups/{groupId}/variance-blocks (200 OK)
 * - POST /api/reconciliation/override/approve (201 CREATED)
 * - GET /api/reconciliation/groups/{groupId}/negative-pool-allowed (200 OK)
 * - GET /api/reconciliation/groups/{groupId}/status (200 OK)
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
    private final ApproveOverrideUseCase approveOverrideUseCase;

    /** Use case for checking negative pool allowance. */
    private final CheckNegativePoolAllowsUseCase checkNegativePoolAllowsUseCase;

    /** Use case for getting reconciliation status. */
    private final GetReconciliationStatusUseCase getReconciliationStatusUseCase;

    /**
     * Constructs a new ReconciliationController with the required use cases.
     *
     * @param syncExternalBalanceUseCase the sync external balance use case
     * @param resolveVarianceUseCase the resolve variance use case
     * @param checkVarianceBlocksUseCase the check variance blocks use case
     * @param approveOverrideUseCase the approve override use case
     * @param checkNegativePoolAllowsUseCase the check negative pool allows
     *                                       use case
     * @param getReconciliationStatusUseCase the get reconciliation status
     *                                       use case
     */
    public ReconciliationController(
            final SyncExternalBalanceUseCase syncExternalBalanceUseCase,
            final ResolveVarianceUseCase resolveVarianceUseCase,
            final CheckVarianceBlocksUseCase checkVarianceBlocksUseCase,
            final ApproveOverrideUseCase approveOverrideUseCase,
            final CheckNegativePoolAllowsUseCase checkNegativePoolAllowsUseCase,
            final GetReconciliationStatusUseCase getReconciliationStatusUseCase
    ) {
        this.syncExternalBalanceUseCase = syncExternalBalanceUseCase;
        this.resolveVarianceUseCase = resolveVarianceUseCase;
        this.checkVarianceBlocksUseCase = checkVarianceBlocksUseCase;
        this.approveOverrideUseCase = approveOverrideUseCase;
        this.checkNegativePoolAllowsUseCase = checkNegativePoolAllowsUseCase;
        this.getReconciliationStatusUseCase = getReconciliationStatusUseCase;
    }

    /**
     * POST /api/reconciliation/sync
     * Sync external balance from M-Koba and compute variance.
     * Returns 201 Created when sync is successful.
     *
     * @param request the sync external balance request
     * @param bookBalance the book balance
     * @return a Mono with the sync external balance response
     */
    @PostMapping("/sync")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<ResponseEntity<SyncExternalBalanceResponse>> syncExternalBalance(
            @RequestBody final SyncExternalBalanceRequest request,
            @RequestParam final BigDecimal bookBalance
    ) {
        return syncExternalBalanceUseCase.execute(request, bookBalance)
            .map(response -> ResponseEntity.status(HttpStatus.CREATED).body(response));
    }

    /**
     * POST /api/reconciliation/resolve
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
     * GET /api/reconciliation/groups/{groupId}/variance-blocks
     * Check if unresolved variance blocks operations.
     *
     * @param groupId the group ID
     * @return a Mono with the check variance blocks response
     */
    @GetMapping("/groups/{groupId}/variance-blocks")
    public Mono<ResponseEntity<CheckVarianceBlocksResponse>> checkVarianceBlocks(
            @PathVariable final UUID groupId
    ) {
        return checkVarianceBlocksUseCase.execute(
                new CheckVarianceBlocksRequest(groupId)
        )
            .map(response -> ResponseEntity.ok(response));
    }

    /**
     * POST /api/reconciliation/override/approve
     * Approve a negative pool disbursement override.
     * Returns 201 Created when override is successfully created.
     *
     * @param request the approve loan disbursement request
     * @return a Mono with the approve override response
     */
    @PostMapping("/override/approve")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<ResponseEntity<ApproveOverrideResponse>> approveOverride(
            // CHECKSTYLE.OFF: LineLength
            @RequestBody final ApproveLoanDisbursementWithNegativePoolOverrideRequest
                    request
            // CHECKSTYLE.ON: LineLength
    ) {
        return approveOverrideUseCase.execute(request)
            .map(response -> ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(response));
    }

    /**
     * GET /api/reconciliation/groups/{groupId}/negative-pool-allowed
     * Check if negative pool disbursement is allowed (with override
     * mark-as-used).
     *
     * CRITICAL: This endpoint marks the override as USED if needed.
     *
     * @param groupId the group ID
     * @param memberId the member ID
     * @param amount the proposed disbursement amount
     * @return a Mono with the check negative pool allows response
     */
    @GetMapping("/groups/{groupId}/negative-pool-allowed")
    public Mono<ResponseEntity<CheckNegativePoolAllowsResponse>>
            checkNegativePoolAllows(
            @PathVariable final UUID groupId,
            @RequestParam final UUID memberId,
            @RequestParam final BigDecimal amount
    ) {
        CheckNegativePoolAllowsRequest request = new CheckNegativePoolAllowsRequest(
            groupId,
            memberId,
            amount,
            null  // currentPoolBalance will be looked up by use case
        );
        return checkNegativePoolAllowsUseCase.execute(request)
            .map(response -> ResponseEntity.ok(response));
    }

    /**
     * GET /api/reconciliation/groups/{groupId}/status
     * Retrieve current reconciliation status (cycle + active overrides).
     *
     * @param groupId the group ID
     * @return a Mono with the reconciliation status response
     */
    @GetMapping("/groups/{groupId}/status")
    public Mono<ResponseEntity<GetReconciliationStatusResponse>>
            getReconciliationStatus(
            @PathVariable final UUID groupId
    ) {
        return getReconciliationStatusUseCase.execute(
                new GetReconciliationStatusRequest(groupId)
        )
            .map(response -> ResponseEntity.ok(response));
    }
}
// CHECKSTYLE.ON: HiddenField
