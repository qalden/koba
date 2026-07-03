package tz.co.kobatrust.loan.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.data.repository.query.Param;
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

    /**
     * Find loans by group ID and status.
     *
     * @param groupId the group ID
     * @param status the loan status
     * @return a Flux of loan entities
     */
    @Query("SELECT * FROM loans WHERE group_id = :groupId AND status = :status")
    Flux<LoanEntity> findByGroupIdAndStatus(
            @Param("groupId") UUID groupId,
            @Param("status") String status);

    /**
     * Find loans by group ID and borrower ID.
     *
     * @param groupId the group ID
     * @param borrowerId the borrower ID
     * @return a Flux of loan entities
     */
    @Query("SELECT * FROM loans WHERE group_id = :groupId AND borrower_id = :borrowerId")
    Flux<LoanEntity> findByGroupIdAndBorrowerId(
            @Param("groupId") UUID groupId,
            @Param("borrowerId") UUID borrowerId);

    /**
     * Find loans by group ID, status, and borrower ID.
     *
     * @param groupId the group ID
     * @param status the loan status
     * @param borrowerId the borrower ID
     * @return a Flux of loan entities
     */
    @Query("SELECT * FROM loans WHERE group_id = :groupId "
            + "AND status = :status AND borrower_id = :borrowerId")
    Flux<LoanEntity> findByGroupIdAndStatusAndBorrowerId(
            @Param("groupId") UUID groupId,
            @Param("status") String status,
            @Param("borrowerId") UUID borrowerId);
}
