package tz.co.kobatrust.reconciliation.application.usecase;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.reconciliation.application.dto.request.ResolveVarianceRequest;
import tz.co.kobatrust.reconciliation.application.dto.response.ResolveVarianceResponse;
import tz.co.kobatrust.reconciliation.domain.aggregate.ReconciliationCycle;
import tz.co.kobatrust.reconciliation.domain.repository.ReconciliationCycleRepository;

@Component
public class ResolveVarianceUseCase {

    private final ReconciliationCycleRepository cycleRepository;

    public ResolveVarianceUseCase(ReconciliationCycleRepository cycleRepository) {
        this.cycleRepository = cycleRepository;
    }

    public Mono<ResolveVarianceResponse> execute(ResolveVarianceRequest request) {
        return cycleRepository.findLatestByGroupId(request.groupId())
            .flatMap(optionalCycle -> {
                if (optionalCycle.isEmpty()) {
                    return Mono.error(new IllegalArgumentException("No reconciliation cycle found for group"));
                }

                ReconciliationCycle cycle = optionalCycle.get();
                cycle.resolveVariance(request.resolutionNotes());

                return cycleRepository.save(cycle)
                    .then(Mono.fromCallable(() -> new ResolveVarianceResponse(
                        cycle.getGroupId(),
                        cycle.getStatus().name(),
                        cycle.getResolvedAt()
                    )));
            });
    }
}
