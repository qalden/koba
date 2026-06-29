package tz.co.kobatrust.loan.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;

@Repository
public interface LoanR2dbcRepository extends R2dbcRepository<LoanEntity, UUID> {
    Flux<LoanEntity> findByBorrowerId(UUID borrowerId);

    Flux<LoanEntity> findByGroupId(UUID groupId);

    Flux<LoanEntity> findByStatus(String status);
}
