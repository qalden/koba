package tz.co.kobatrust.identity_group.infrastructure.persistence;

import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;
import java.util.UUID;

@Repository
public interface GroupR2dbcRepository extends R2dbcRepository<GroupEntity, UUID> {
    Mono<GroupEntity> findByName(String name);
}
