package tz.co.kobatrust.reconciliation.infrastructure.persistence;

import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ReconciliationCycleR2dbcRepository extends R2dbcRepository<ReconciliationCycleEntity, UUID> {
    Mono<ReconciliationCycleEntity> findFirstByGroupIdOrderBySyncedAtDesc(UUID groupId);
    @Query("SELECT * FROM reconciliation_cycles WHERE group_id = :groupId AND status = :status AND synced_at >= :startAt AND synced_at <= :endAt")
    Flux<ReconciliationCycleEntity> findByGroupIdAndStatusBetweenDates(UUID groupId, String status, LocalDateTime startAt, LocalDateTime endAt);
}
