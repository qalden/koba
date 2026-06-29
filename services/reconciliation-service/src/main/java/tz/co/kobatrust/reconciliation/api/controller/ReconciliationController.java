package tz.co.kobatrust.reconciliation.api.controller;

import java.math.BigDecimal;
import java.util.UUID;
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

    @PostMapping("/sync")
    public Mono<SyncExternalBalanceResponse> syncExternalBalance(
        @RequestBody SyncExternalBalanceRequest request,
        @RequestParam BigDecimal bookBalance
    ) {
        return syncExternalBalanceUseCase.execute(request, bookBalance);
    }

    @PostMapping("/resolve")
    public Mono<ResolveVarianceResponse> resolveVariance(
        @RequestBody ResolveVarianceRequest request
    ) {
        return resolveVarianceUseCase.execute(request);
    }

    @GetMapping("/variance-block-status")
    public Mono<CheckVarianceBlocksResponse> checkVarianceBlocks(
        @RequestParam UUID groupId
    ) {
        return checkVarianceBlocksUseCase.execute(new CheckVarianceBlocksRequest(groupId));
    }

    @PostMapping("/negative-pool-override")
    public Mono<ApproveOverrideResponse> approveLoanDisbursementWithOverride(
        @RequestBody ApproveLoanDisbursementWithNegativePoolOverrideRequest request
    ) {
        return approveLoanDisbursementUseCase.execute(request);
    }

    @PostMapping("/check-negative-pool")
    public Mono<CheckNegativePoolAllowsResponse> checkNegativePoolAllows(
        @RequestBody CheckNegativePoolAllowsRequest request
    ) {
        return checkNegativePoolAllowsUseCase.execute(request);
    }

    @GetMapping("/status")
    public Mono<GetReconciliationStatusResponse> getReconciliationStatus(
        @RequestParam UUID groupId
    ) {
        return getReconciliationStatusUseCase.execute(new GetReconciliationStatusRequest(groupId));
    }
}
