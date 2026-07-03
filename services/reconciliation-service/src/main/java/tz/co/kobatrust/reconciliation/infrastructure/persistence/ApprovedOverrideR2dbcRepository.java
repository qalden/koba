package tz.co.kobatrust.reconciliation.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.data.repository.query.Param;
import reactor.core.publisher.Flux;

public interface ApprovedOverrideR2dbcRepository extends R2dbcRepository<ApprovedOverrideEntity, UUID> {
    @Query("SELECT * FROM approved_overrides WHERE group_id = :groupId AND member_id = :memberId AND status = 'ACTIVE' AND expires_at > CURRENT_TIMESTAMP ORDER BY expires_at ASC")
    Flux<ApprovedOverrideEntity> findActiveByGroupIdAndMemberId(@Param("groupId") UUID groupId, @Param("memberId") UUID memberId);

    @Query("SELECT * FROM approved_overrides WHERE group_id = :groupId AND status = 'ACTIVE' AND expires_at > CURRENT_TIMESTAMP ORDER BY expires_at ASC")
    Flux<ApprovedOverrideEntity> findActiveByGroupId(@Param("groupId") UUID groupId);
}
