package tz.co.kobatrust.reconciliation.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.reconciliation.domain.aggregate.ApprovedOverride;
import tz.co.kobatrust.reconciliation.domain.repository.ApprovedOverrideRepository;
import tz.co.kobatrust.reconciliation.infrastructure.messaging.EventPublisher;

@Repository
public class ApprovedOverrideRepositoryImpl implements ApprovedOverrideRepository {

    private final ApprovedOverrideR2dbcRepository r2dbcRepository;
    private final EventPublisher eventPublisher;

    public ApprovedOverrideRepositoryImpl(
        ApprovedOverrideR2dbcRepository r2dbcRepository,
        EventPublisher eventPublisher
    ) {
        this.r2dbcRepository = r2dbcRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public Mono<Void> save(ApprovedOverride override) {
        return r2dbcRepository.save(ApprovedOverrideEntity.fromDomain(override))
            .then(Flux.fromIterable(override.getDomainEvents())
                .flatMap(eventPublisher::publish)
                .then());
    }

    @Override
    public Mono<Optional<ApprovedOverride>> findById(UUID id) {
        return r2dbcRepository.findById(id)
            .map(entity -> Optional.of(entity.toDomain()))
            .switchIfEmpty(Mono.just(Optional.empty()));
    }

    @Override
    public Flux<ApprovedOverride> findActiveByGroupIdAndMemberId(UUID groupId, UUID memberId) {
        return r2dbcRepository.findActiveByGroupIdAndMemberId(groupId, memberId)
            .map(ApprovedOverrideEntity::toDomain);
    }

    @Override
    public Flux<ApprovedOverride> findActiveByGroupId(UUID groupId) {
        return r2dbcRepository.findActiveByGroupId(groupId)
            .map(ApprovedOverrideEntity::toDomain);
    }
}
