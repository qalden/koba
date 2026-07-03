package tz.co.kobatrust.loan.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;

@Repository
public interface LoanR2dbcRepository extends R2dbcRepository<LoanEntity, UUID> {
    /**
     * Find all loans for a given borrower.
     *
     * @param borrowerId the borrower ID
     * @return a Flux of loan entities
     */
    Flux<LoanEntity> findByBorrowerId(UUID borrowerId);

    /**
     * Find all loans for a given group.
     *
     * @param groupId the group ID
     * @return a Flux of loan entities
     */
    Flux<LoanEntity> findByGroupId(UUID groupId);

    /**
     * Find all loans with a given status.
     *
     * @param status the loan status
     * @return a Flux of loan entities
     */
    Flux<LoanEntity> findByStatus(String status);
}
