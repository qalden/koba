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

@Repository
public class LoanRepositoryImpl implements LoanRepository {

    private final LoanR2dbcRepository r2dbcRepository;
    private final EventPublisher eventPublisher;

    public LoanRepositoryImpl(LoanR2dbcRepository r2dbcRepository, EventPublisher eventPublisher) {
        this.r2dbcRepository = r2dbcRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public Mono<Void> save(Loan loan) {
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
    public Mono<Optional<Loan>> findById(UUID id) {
        return r2dbcRepository.findById(id)
            .map(entity -> Optional.of(entity.toDomain()))
            .switchIfEmpty(Mono.just(Optional.empty()));
    }

    @Override
    public Flux<Loan> findByBorrowerId(UUID borrowerId) {
        return r2dbcRepository.findByBorrowerId(borrowerId)
            .map(LoanEntity::toDomain);
    }

    @Override
    public Flux<Loan> findByGroupId(UUID groupId) {
        return r2dbcRepository.findByGroupId(groupId)
            .map(LoanEntity::toDomain);
    }

    @Override
    public Flux<Loan> findByStatus(LoanStatus status) {
        return r2dbcRepository.findByStatus(status.name())
            .map(LoanEntity::toDomain);
    }
}
