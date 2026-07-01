package tz.co.kobatrust.identity_group.infrastructure.persistence;

import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;
import java.util.UUID;

@Repository
public interface GroupR2dbcRepository extends R2dbcRepository<GroupEntity, UUID> {
    Mono<GroupEntity> findByName(String name);

    @Modifying
    @Query("UPDATE groups SET member_count = member_count + 1 WHERE id = :groupId")
    Mono<Void> incrementMemberCount(UUID groupId);

    @Modifying
    @Query("UPDATE groups SET member_count = CASE WHEN member_count > 0 THEN member_count - 1 ELSE 0 END WHERE id = :groupId")
    Mono<Void> decrementMemberCount(UUID groupId);
}
