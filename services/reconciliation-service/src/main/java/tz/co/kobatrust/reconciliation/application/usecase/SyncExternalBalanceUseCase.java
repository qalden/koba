package tz.co.kobatrust.reconciliation.application.usecase;

import java.math.BigDecimal;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.reconciliation.application.dto.request.SyncExternalBalanceRequest;
import tz.co.kobatrust.reconciliation.application.dto.response.SyncExternalBalanceResponse;
import tz.co.kobatrust.reconciliation.domain.aggregate.ReconciliationCycle;
import tz.co.kobatrust.reconciliation.domain.repository.ReconciliationCycleRepository;

@Component
public class SyncExternalBalanceUseCase {

    private final ReconciliationCycleRepository cycleRepository;

    public SyncExternalBalanceUseCase(ReconciliationCycleRepository cycleRepository) {
        this.cycleRepository = cycleRepository;
    }

    public Mono<SyncExternalBalanceResponse> execute(
        SyncExternalBalanceRequest request,
        BigDecimal bookBalance
    ) {
        ReconciliationCycle cycle = ReconciliationCycle.syncFromExternal(
            request.groupId(),
            request.externalBalance(),
            bookBalance
        );

        return cycleRepository.save(cycle)
            .then(Mono.fromCallable(() -> new SyncExternalBalanceResponse(
                cycle.getGroupId(),
                cycle.getVariance(),
                cycle.getStatus().name()
            )));
    }
}
