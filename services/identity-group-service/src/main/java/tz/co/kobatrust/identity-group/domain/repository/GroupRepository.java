package tz.co.kobatrust.identity_group.domain.repository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.domain.aggregate.Group;
import tz.co.kobatrust.identity_group.domain.value.GroupRules;
import java.util.UUID;

public interface GroupRepository {
    Mono<Void> save(Group group);
    Mono<Group> findById(UUID id);
    Mono<Group> findByName(String name);
    Flux<Group> findAll();

    /**
     * Updates group rules and publishes GroupRulesUpdated event.
     */
    Mono<Void> updateRules(UUID groupId, GroupRules newRules);

    /**
     * Increments the member count for a group.
     */
    Mono<Void> incrementMemberCount(UUID groupId);

    /**
     * Decrements the member count for a group.
     */
    Mono<Void> decrementMemberCount(UUID groupId);
}
