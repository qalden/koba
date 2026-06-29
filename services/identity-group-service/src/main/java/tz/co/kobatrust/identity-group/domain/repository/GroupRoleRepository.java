package tz.co.kobatrust.identity_group.domain.repository;

import java.util.UUID;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.domain.aggregate.GroupRole;

public interface GroupRoleRepository {
    Mono<Void> save(GroupRole groupRole);
    Mono<GroupRole> findById(UUID id);
    Mono<GroupRole> findByMemberIdAndGroupId(UUID memberId, UUID groupId);
}
