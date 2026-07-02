package tz.co.kobatrust.ledger.domain.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.ledger.domain.aggregate.Transaction;

public interface TransactionRepository {
    Mono<Transaction> save(Transaction transaction);
    Mono<Optional<Transaction>> findById(UUID id);
    Flux<Transaction> findByGroupId(UUID groupId);
    Flux<Transaction> findByMemberId(UUID memberId);
    Flux<Transaction> findByGroupIdAndMemberId(UUID groupId, UUID memberId);
    Flux<Transaction> findByGroupIdAndRecordedDateBetween(UUID groupId, LocalDate from, LocalDate to);
}
