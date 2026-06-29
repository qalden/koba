package tz.co.kobatrust.ledger.infrastructure.persistence;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Flux;

public interface TransactionR2dbcRepository extends R2dbcRepository<TransactionEntity, UUID> {
    Flux<TransactionEntity> findByGroupId(UUID groupId);
    Flux<TransactionEntity> findByMemberId(UUID memberId);
    @Query("SELECT * FROM transactions WHERE group_id = :groupId AND member_id = :memberId")
    Flux<TransactionEntity> findByGroupIdAndMemberId(UUID groupId, UUID memberId);
    @Query("SELECT * FROM transactions WHERE group_id = :groupId AND recorded_date BETWEEN :from AND :to")
    Flux<TransactionEntity> findByGroupIdAndRecordedDateBetween(UUID groupId, LocalDate from, LocalDate to);
}
