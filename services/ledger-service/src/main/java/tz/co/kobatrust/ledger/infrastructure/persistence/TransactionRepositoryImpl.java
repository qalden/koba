package tz.co.kobatrust.ledger.infrastructure.persistence;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.ledger.domain.aggregate.Transaction;
import tz.co.kobatrust.ledger.domain.repository.TransactionRepository;
import tz.co.kobatrust.ledger.infrastructure.messaging.EventPublisher;

@Repository
public class TransactionRepositoryImpl implements TransactionRepository {

    private final TransactionR2dbcRepository r2dbcRepository;
    private final EventPublisher eventPublisher;

    public TransactionRepositoryImpl(
        TransactionR2dbcRepository r2dbcRepository,
        EventPublisher eventPublisher
    ) {
        this.r2dbcRepository = r2dbcRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public Mono<Transaction> save(Transaction transaction) {
        return r2dbcRepository.save(TransactionEntity.fromDomain(transaction))
            .flatMap(savedEntity -> Flux.fromIterable(transaction.getDomainEvents())
                .flatMap(eventPublisher::publish)
                .then(Mono.just(savedEntity.toDomain())));
    }

    @Override
    public Mono<Optional<Transaction>> findById(UUID id) {
        return r2dbcRepository.findById(id)
            .map(entity -> Optional.of(entity.toDomain()))
            .switchIfEmpty(Mono.just(Optional.empty()));
    }

    @Override
    public Flux<Transaction> findByGroupId(UUID groupId) {
        return r2dbcRepository.findByGroupId(groupId)
            .map(TransactionEntity::toDomain);
    }

    @Override
    public Flux<Transaction> findByMemberId(UUID memberId) {
        return r2dbcRepository.findByMemberId(memberId)
            .map(TransactionEntity::toDomain);
    }

    @Override
    public Flux<Transaction> findByGroupIdAndMemberId(UUID groupId, UUID memberId) {
        return r2dbcRepository.findByGroupIdAndMemberId(groupId, memberId)
            .map(TransactionEntity::toDomain);
    }

    @Override
    public Flux<Transaction> findByGroupIdAndRecordedDateBetween(UUID groupId, LocalDate from, LocalDate to) {
        return r2dbcRepository.findByGroupIdAndRecordedDateBetween(groupId, from, to)
            .map(TransactionEntity::toDomain);
    }
}
