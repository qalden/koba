package tz.co.kobatrust.reconciliation.application.usecase;

import java.util.List;
import java.util.UUID;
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
        return cycleRepository.findLatestByGroupId(request.groupId())
            .flatMap(optionalCycle -> {
                ReconciliationCycleResponse cycleResponse = optionalCycle
                    .map(this::mapCycleToResponse)
                    .orElse(null);
                
                return overrideRepository.findActiveByGroupIdAndMemberId(request.groupId(), null)
                    .map(this::mapOverrideToResponse)
                    .collectList()
                    .map(overrides -> new GetReconciliationStatusResponse(
                        request.groupId(),
                        cycleResponse,
                        overrides
                    ));
            });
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
            cycle.getResolvedAt()
        );
    }

    private ApprovedOverrideResponse mapOverrideToResponse(ApprovedOverride override) {
        return new ApprovedOverrideResponse(
            override.getId(),
            override.getGroupId(),
            override.getMemberId(),
            override.getDisbursementAmount(),
            override.getStatus().name(),
            override.getExpiresAt(),
            override.getApprovedAt()
        );
    }
}
