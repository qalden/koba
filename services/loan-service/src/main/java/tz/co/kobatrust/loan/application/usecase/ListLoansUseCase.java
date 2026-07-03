package tz.co.kobatrust.loan.application.usecase;

import java.time.LocalDate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import tz.co.kobatrust.loan.api.dto.request.ListLoansRequest;
import tz.co.kobatrust.loan.api.dto.response.LoanResponse;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.repository.LoanRepository;
import tz.co.kobatrust.loan.domain.value.LoanStatus;

@Component
public final class ListLoansUseCase {

    /** Repository for loan persistence. */
    private final LoanRepository loanRepository;

    /**
     * Constructs a new ListLoansUseCase with the required repository.
     *
     * @param loanRepository the loan repository
     */
    @SuppressWarnings("checkstyle:HiddenField")
    public ListLoansUseCase(final LoanRepository loanRepository) {
        this.loanRepository = loanRepository;
    }

    /**
     * Executes the list loans use case.
     *
     * @param request the list loans request
     * @return a Flux with the list of loan responses
     */
    public Flux<LoanResponse> execute(final ListLoansRequest request) {
        Flux<Loan> loans;

        // Determine which query path to use based on filters
        if (request.status() != null && request.borrowerId() != null) {
            // Both filters: status AND borrowerId
            LoanStatus statusEnum = LoanStatus.fromCode(request.status());
            loans = loanRepository.findByGroupIdAndStatusAndBorrowerId(
                request.groupId(),
                statusEnum,
                request.borrowerId()
            );
        } else if (request.status() != null) {
            // Status filter only
            LoanStatus statusEnum = LoanStatus.fromCode(request.status());
            loans = loanRepository.findByGroupIdAndStatus(
                request.groupId(),
                statusEnum
            );
        } else if (request.borrowerId() != null) {
            // BorrowerId filter only
            loans = loanRepository.findByGroupIdAndBorrowerId(
                request.groupId(),
                request.borrowerId()
            );
        } else {
            // No filters: all loans in group
            loans = loanRepository.findByGroupId(request.groupId());
        }

        return loans.map(this::toResponse);
    }

    /**
     * Converts a Loan aggregate to a LoanResponse DTO.
     *
     * @param loan the loan aggregate
     * @return the loan response
     */
    private LoanResponse toResponse(final Loan loan) {
        return new LoanResponse(
            loan.getId(),
            loan.getBorrowerId(),
            loan.getGroupId(),
            loan.getTerms().getPrincipal().getAmount(),
            loan.getTerms().getInterestRatePercent(),
            loan.getTerms().getCycleDays(),
            loan.getTerms().getDisbursementDate(),
            loan.getTerms().getEndDate(),
            loan.getTotalInterestDue().getAmount(),
            loan.getTotalPenaltiesDue().getAmount(),
            loan.getTotalRepaid().getAmount(),
            loan.getStatus(),
            loan.getDaysOverdue(LocalDate.now())
        );
    }
}
