package tz.co.kobatrust.reconciliation.application.usecase;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.reconciliation.application.dto.request.GetReconciliationStatusRequest;
import tz.co.kobatrust.reconciliation.application.dto.response.ApprovedOverrideResponse;
import tz.co.kobatrust.reconciliation.application.dto.response.GetReconciliationStatusResponse;
import tz.co.kobatrust.reconciliation.application.dto.response.ReconciliationCycleResponse;
import tz.co.kobatrust.reconciliation.domain.aggregate.ApprovedOverride;
import tz.co.kobatrust.reconciliation.domain.aggregate.ReconciliationCycle;
import tz.co.kobatrust.reconciliation.domain.repository.ApprovedOverrideRepository;
import tz.co.kobatrust.reconciliation.domain.repository.ReconciliationCycleRepository;

/**
 * Use case: Retrieve current reconciliation status for a group.
 *
 * FLOW:
 * 1. Fetch latest reconciliation cycle
 * 2. Fetch all active overrides for the group
 * 3. Map aggregates to response DTOs
 * 4. Return comprehensive status
 */
@Component
public class GetReconciliationStatusUseCase {

    private final ReconciliationCycleRepository cycleRepository;
    private final ApprovedOverrideRepository overrideRepository;

    public GetReconciliationStatusUseCase(
        ReconciliationCycleRepository cycleRepository,
        ApprovedOverrideRepository overrideRepository
    ) {
        this.cycleRepository = cycleRepository;
        this.overrideRepository = overrideRepository;
    }

    public Mono<GetReconciliationStatusResponse> execute(GetReconciliationStatusRequest request) {
        Mono<Optional<ReconciliationCycleResponse>> cycleResponseMono = cycleRepository
            .findLatestByGroupId(request.groupId())
            .map(optionalCycle -> optionalCycle.map(this::mapCycleToResponse));

        Mono<List<ApprovedOverrideResponse>> overridesResponseMono = overrideRepository
            .findActiveByGroupId(request.groupId())
            .map(this::mapOverrideToResponse)
            .collectList();

        return Mono.zip(cycleResponseMono, overridesResponseMono)
            .map(tuple -> new GetReconciliationStatusResponse(
                tuple.getT1().orElse(null),
                tuple.getT2(),
                false
            ));
    }

    private ReconciliationCycleResponse mapCycleToResponse(ReconciliationCycle cycle) {
        return new ReconciliationCycleResponse(
            cycle.getId(),
            cycle.getGroupId(),
            cycle.getBookBalance(),
            cycle.getExternalBalance(),
            cycle.getVariance(),
            cycle.getStatus().name(),
            cycle.getSyncedAt(),
            cycle.getResolvedAt(),
            cycle.getResolutionNotes()
        );
    }

    private ApprovedOverrideResponse mapOverrideToResponse(ApprovedOverride override) {
        return new ApprovedOverrideResponse(
            override.getId(),
            override.getGroupId(),
            override.getMemberId(),
            override.getDisbursementAmount(),
            override.getApprovedAt(),
            override.getExpiresAt(),
            override.getStatus().name(),
            override.isActive()
        );
    }
}
