package tz.co.kobatrust.reconciliation.domain.repository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.reconciliation.domain.aggregate.ReconciliationCycle;
import tz.co.kobatrust.reconciliation.domain.value.ReconciliationStatus;

public interface ReconciliationCycleRepository {
    Mono<Void> save(ReconciliationCycle cycle);
    Mono<Optional<ReconciliationCycle>> findById(UUID id);
    Mono<Optional<ReconciliationCycle>> findLatestByGroupId(UUID groupId);
    Flux<ReconciliationCycle> findByGroupIdAndStatusBetweenDates(
        UUID groupId,
        ReconciliationStatus status,
        LocalDate start,
        LocalDate end
    );
}
