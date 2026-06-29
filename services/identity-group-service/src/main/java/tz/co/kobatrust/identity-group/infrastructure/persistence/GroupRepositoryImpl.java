package tz.co.kobatrust.identity_group.infrastructure.persistence;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.domain.aggregate.Group;
import tz.co.kobatrust.identity_group.domain.repository.GroupRepository;
import tz.co.kobatrust.identity_group.infrastructure.messaging.EventPublisher;
import java.util.UUID;

@Component
public class GroupRepositoryImpl implements GroupRepository {
    private final GroupR2dbcRepository r2dbcRepository;
    private final EventPublisher eventPublisher;

    public GroupRepositoryImpl(GroupR2dbcRepository r2dbcRepository, EventPublisher eventPublisher) {
        this.r2dbcRepository = r2dbcRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public Mono<Void> save(Group group) {
        return r2dbcRepository.save(GroupEntity.fromDomain(group))
            .then(publishDomainEvents(group));
    }

    @Override
    public Mono<Group> findById(UUID id) {
        return r2dbcRepository.findById(id).map(GroupEntity::toDomain);
    }

    @Override
    public Mono<Group> findByName(String name) {
        return r2dbcRepository.findByName(name).map(GroupEntity::toDomain);
    }

    @Override
    public Flux<Group> findAll() {
        return r2dbcRepository.findAll().map(GroupEntity::toDomain);
    }

    private Mono<Void> publishDomainEvents(Group group) {
        return Flux.fromIterable(group.getDomainEvents())
            .flatMap(eventPublisher::publish)
            .then();
    }
}
