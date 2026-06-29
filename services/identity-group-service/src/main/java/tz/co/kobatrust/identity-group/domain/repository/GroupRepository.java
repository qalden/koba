package tz.co.kobatrust.identity_group.domain.repository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.domain.aggregate.Group;
import java.util.UUID;

public interface GroupRepository {
    Mono<Void> save(Group group);
    Mono<Group> findById(UUID id);
    Mono<Group> findByName(String name);
    Flux<Group> findAll();
}
