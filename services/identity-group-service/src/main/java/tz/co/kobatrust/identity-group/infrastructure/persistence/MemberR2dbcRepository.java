package tz.co.kobatrust.identity_group.infrastructure.persistence;

import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.util.UUID;

@Repository
public interface MemberR2dbcRepository extends R2dbcRepository<MemberEntity, UUID> {
    Mono<MemberEntity> findByEmail(String email);
    Flux<MemberEntity> findByGroupId(UUID groupId);
}
