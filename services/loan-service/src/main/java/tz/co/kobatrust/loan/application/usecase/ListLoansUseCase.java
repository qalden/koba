package tz.co.kobatrust.loan.application.usecase;

import java.time.LocalDate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import tz.co.kobatrust.loan.api.dto.request.ListLoansRequest;
import tz.co.kobatrust.loan.api.dto.response.LoanResponse;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.repository.LoanRepository;

@Component
public final class ListLoansUseCase {

    /** Repository for loan persistence. */
    private final LoanRepository loanRepository;

    /**
     * Constructs a new ListLoansUseCase with the required repository.
     *
     * @param loanRepository the loan repository
     */
    // CHECKSTYLE.OFF: HiddenField
    // CHECKSTYLE.OFF: HiddenField
    public ListLoansUseCase(final LoanRepository loanRepository) {
        // CHECKSTYLE.ON: HiddenField
        this.loanRepository = loanRepository;
    }
    // CHECKSTYLE.ON: HiddenField

    /**
     * Executes the list loans use case.
     *
     * @param request the list loans request
     * @return a Flux with the list of loan responses
     */
    public Flux<LoanResponse> execute(final ListLoansRequest request) {
        return loanRepository.findByGroupId(request.groupId())
            .map(this::toResponse);
    }
    // CHECKSTYLE.ON: HiddenField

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
    // CHECKSTYLE.ON: HiddenField
}
