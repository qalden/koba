package tz.co.kobatrust.reconciliation.application.usecase;

import java.time.LocalDateTime;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.reconciliation.application.dto.request.CheckVarianceBlocksRequest;
import tz.co.kobatrust.reconciliation.application.dto.response.CheckVarianceBlocksResponse;
import tz.co.kobatrust.reconciliation.domain.repository.ReconciliationCycleRepository;
import tz.co.kobatrust.reconciliation.domain.service.ReconciliationGuardrailService;

@Component
public class CheckVarianceBlocksUseCase {

    private final ReconciliationGuardrailService guardrailService;
    private final ReconciliationCycleRepository cycleRepository;

    public CheckVarianceBlocksUseCase(
        ReconciliationGuardrailService guardrailService,
        ReconciliationCycleRepository cycleRepository
    ) {
        this.guardrailService = guardrailService;
        this.cycleRepository = cycleRepository;
    }

    public Mono<CheckVarianceBlocksResponse> execute(CheckVarianceBlocksRequest request) {
        return guardrailService.checkVarianceBlocks(request.groupId(), cycleRepository)
            .then(Mono.just(new CheckVarianceBlocksResponse(false, "Variance is resolved or no unresolved variance exists")))
            .onErrorResume(e -> Mono.just(new CheckVarianceBlocksResponse(true, e.getMessage())));
    }
}
