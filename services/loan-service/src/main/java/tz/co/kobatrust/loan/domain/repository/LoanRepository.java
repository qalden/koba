package tz.co.kobatrust.loan.domain.repository;

import java.util.Optional;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.value.LoanStatus;

public interface LoanRepository {
    Mono<Void> save(Loan loan);

    Mono<Optional<Loan>> findById(UUID id);

    Flux<Loan> findByBorrowerId(UUID borrowerId);

    Flux<Loan> findByGroupId(UUID groupId);

    Flux<Loan> findByStatus(LoanStatus status);
}
