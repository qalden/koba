package tz.co.kobatrust.loan.domain.repository;

import java.util.Optional;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.value.LoanStatus;

/**
 * Repository interface for Loan aggregates.
 */
public interface LoanRepository {

    /**
     * Saves a loan.
     *
     * @param loan the loan to save
     * @return a Mono that completes when the save is done
     */
    Mono<Void> save(Loan loan);

    /**
     * Finds a loan by ID.
     *
     * @param id the loan ID
     * @return a Mono with an optional Loan
     */
    Mono<Optional<Loan>> findById(UUID id);

    /**
     * Finds loans by borrower ID.
     *
     * @param borrowerId the borrower ID
     * @return a Flux of loans
     */
    Flux<Loan> findByBorrowerId(UUID borrowerId);

    /**
     * Finds loans by group ID.
     *
     * @param groupId the group ID
     * @return a Flux of loans
     */
    Flux<Loan> findByGroupId(UUID groupId);

    /**
     * Finds loans by status.
     *
     * @param status the loan status
     * @return a Flux of loans
     */
    Flux<Loan> findByStatus(LoanStatus status);

    /**
     * Finds loans by group ID and status.
     *
     * @param groupId the group ID
     * @param status the loan status
     * @return a Flux of loans
     */
    Flux<Loan> findByGroupIdAndStatus(UUID groupId, LoanStatus status);

    /**
     * Finds loans by group ID and borrower ID.
     *
     * @param groupId the group ID
     * @param borrowerId the borrower ID
     * @return a Flux of loans
     */
    Flux<Loan> findByGroupIdAndBorrowerId(UUID groupId, UUID borrowerId);

    /**
     * Finds loans by group ID, status, and borrower ID.
     *
     * @param groupId the group ID
     * @param status the loan status
     * @param borrowerId the borrower ID
     * @return a Flux of loans
     */
    Flux<Loan> findByGroupIdAndStatusAndBorrowerId(
        UUID groupId,
        LoanStatus status,
        UUID borrowerId
    );
}

