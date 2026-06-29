package tz.co.kobatrust.reconciliation.infrastructure.persistence;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.reconciliation.domain.aggregate.ReconciliationCycle;
import tz.co.kobatrust.reconciliation.domain.repository.ReconciliationCycleRepository;
import tz.co.kobatrust.reconciliation.domain.value.ReconciliationStatus;
import tz.co.kobatrust.reconciliation.infrastructure.messaging.EventPublisher;

@Repository
public class ReconciliationCycleRepositoryImpl implements ReconciliationCycleRepository {

    private final ReconciliationCycleR2dbcRepository r2dbcRepository;
    private final EventPublisher eventPublisher;

    public ReconciliationCycleRepositoryImpl(
        ReconciliationCycleR2dbcRepository r2dbcRepository,
        EventPublisher eventPublisher
    ) {
        this.r2dbcRepository = r2dbcRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public Mono<Void> save(ReconciliationCycle cycle) {
        return r2dbcRepository.save(ReconciliationCycleEntity.fromDomain(cycle))
            .then(Flux.fromIterable(cycle.getDomainEvents())
                .flatMap(eventPublisher::publish)
                .then());
    }

    @Override
    public Mono<Optional<ReconciliationCycle>> findById(UUID id) {
        return r2dbcRepository.findById(id)
            .map(entity -> Optional.of(entity.toDomain()))
            .switchIfEmpty(Mono.just(Optional.empty()));
    }

    @Override
    public Mono<Optional<ReconciliationCycle>> findLatestByGroupId(UUID groupId) {
        return r2dbcRepository.findFirstByGroupIdOrderBySyncedAtDesc(groupId)
            .map(entity -> Optional.of(entity.toDomain()))
            .switchIfEmpty(Mono.just(Optional.empty()));
    }

    @Override
    public Flux<ReconciliationCycle> findByGroupIdAndStatusBetweenDates(
        UUID groupId,
        ReconciliationStatus status,
        LocalDate start,
        LocalDate end
    ) {
        LocalDateTime startDateTime = start.atStartOfDay();
        LocalDateTime endDateTime = end.atTime(LocalTime.MAX);
        return r2dbcRepository.findByGroupIdAndStatusBetweenDates(groupId, status.name(), startDateTime, endDateTime)
            .map(ReconciliationCycleEntity::toDomain);
    }
}
