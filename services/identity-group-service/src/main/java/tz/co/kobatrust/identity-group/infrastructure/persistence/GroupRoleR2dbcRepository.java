package tz.co.kobatrust.identity_group.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Mono;

public interface GroupRoleR2dbcRepository extends R2dbcRepository<GroupRoleEntity, UUID> {
    @Query("SELECT * FROM group_roles WHERE member_id = :memberId AND group_id = :groupId")
    Mono<GroupRoleEntity> findByMemberIdAndGroupId(UUID memberId, UUID groupId);
}
