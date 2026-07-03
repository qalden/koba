package tz.co.kobatrust.loan.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.repository.LoanRepository;
import tz.co.kobatrust.loan.domain.value.LoanStatus;
import tz.co.kobatrust.loan.infrastructure.messaging.EventPublisher;

/**
 * Repository implementation for Loan aggregates using R2DBC.
 */
@Repository
public final class LoanRepositoryImpl implements LoanRepository {

    /** R2DBC repository for low-level database access. */
    private final LoanR2dbcRepository r2dbcRepository;

    /** Event publisher for domain events. */
    private final EventPublisher eventPublisher;

    /**
     * Constructs a new LoanRepositoryImpl.
     *
     * @param r2dbcRepository the R2DBC repository
     * @param eventPublisher the event publisher
     */
    @SuppressWarnings("checkstyle:HiddenField")
    public LoanRepositoryImpl(
            final LoanR2dbcRepository r2dbcRepository,
            final EventPublisher eventPublisher) {
        this.r2dbcRepository = r2dbcRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public Mono<Void> save(final Loan loan) {
        return r2dbcRepository.save(LoanEntity.fromDomain(loan))
            .then(
                Mono.fromRunnable(() ->
                    loan.getDomainEvents()
                        .forEach(event ->
                            eventPublisher.publish(event).subscribe()
                        )
                )
            );
    }

    @Override
    public Mono<Optional<Loan>> findById(final UUID id) {
        return r2dbcRepository.findById(id)
            .map(entity -> Optional.of(entity.toDomain()))
            .switchIfEmpty(Mono.just(Optional.empty()));
    }

    @Override
    public Flux<Loan> findByBorrowerId(final UUID borrowerId) {
        return r2dbcRepository.findByBorrowerId(borrowerId)
            .map(LoanEntity::toDomain);
    }

    @Override
    public Flux<Loan> findByGroupId(final UUID groupId) {
        return r2dbcRepository.findByGroupId(groupId)
            .map(LoanEntity::toDomain);
    }

    @Override
    public Flux<Loan> findByStatus(final LoanStatus status) {
        return r2dbcRepository.findByStatus(status.name())
            .map(LoanEntity::toDomain);
    }

    @Override
    public Flux<Loan> findByGroupIdAndStatus(
            final UUID groupId,
            final LoanStatus status) {
        return r2dbcRepository.findByGroupIdAndStatus(groupId, status.name())
            .map(LoanEntity::toDomain);
    }

    @Override
    public Flux<Loan> findByGroupIdAndBorrowerId(
            final UUID groupId,
            final UUID borrowerId) {
        return r2dbcRepository.findByGroupIdAndBorrowerId(groupId, borrowerId)
            .map(LoanEntity::toDomain);
    }

    @Override
    public Flux<Loan> findByGroupIdAndStatusAndBorrowerId(
            final UUID groupId,
            final LoanStatus status,
            final UUID borrowerId) {
        return r2dbcRepository.findByGroupIdAndStatusAndBorrowerId(
                groupId,
                status.name(),
                borrowerId)
            .map(LoanEntity::toDomain);
    }
}
