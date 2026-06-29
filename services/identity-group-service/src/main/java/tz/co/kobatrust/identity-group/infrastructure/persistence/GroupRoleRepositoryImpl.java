package tz.co.kobatrust.identity_group.infrastructure.persistence;

import java.util.UUID;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.domain.aggregate.GroupRole;
import tz.co.kobatrust.identity_group.domain.repository.GroupRoleRepository;

@Repository
public class GroupRoleRepositoryImpl implements GroupRoleRepository {

    private final GroupRoleR2dbcRepository r2dbcRepository;

    public GroupRoleRepositoryImpl(GroupRoleR2dbcRepository r2dbcRepository) {
        this.r2dbcRepository = r2dbcRepository;
    }

    @Override
    public Mono<Void> save(GroupRole groupRole) {
        return r2dbcRepository.save(GroupRoleEntity.fromDomain(groupRole))
            .then();
    }

    @Override
    public Mono<GroupRole> findById(UUID id) {
        return r2dbcRepository.findById(id)
            .map(GroupRoleEntity::toDomain);
    }

    @Override
    public Mono<GroupRole> findByMemberIdAndGroupId(UUID memberId, UUID groupId) {
        return r2dbcRepository.findByMemberIdAndGroupId(memberId, groupId)
            .map(GroupRoleEntity::toDomain);
    }
}
