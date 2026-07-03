package tz.co.kobatrust.loan.application.usecase;

import java.time.LocalDate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.loan.api.dto.request.GetLoanRequest;
import tz.co.kobatrust.loan.api.dto.response.LoanResponse;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.exception.LoanNotFoundException;
import tz.co.kobatrust.loan.domain.repository.LoanRepository;

@Component
public final class GetLoanUseCase {

    /** Repository for loan persistence. */
    private final LoanRepository loanRepository;

    /**
     * Constructs a new GetLoanUseCase with the required repository.
     *
     * @param loanRepository the loan repository
     */
    // CHECKSTYLE.OFF: HiddenField
    public GetLoanUseCase(final LoanRepository loanRepository) {
        this.loanRepository = loanRepository;
    }
    // CHECKSTYLE.ON: HiddenField

    /**
     * Executes the get loan use case.
     *
     * @param request the get loan request
     * @return a Mono with the loan response
     */
    public Mono<LoanResponse> execute(final GetLoanRequest request) {
        return loanRepository.findById(request.id())
            .flatMap(optLoan -> {
                if (optLoan.isPresent()) {
                    return Mono.just(optLoan.get());
                } else {
                    String msg = "Loan not found: " + request.id();
                    return Mono.error(new LoanNotFoundException(msg));
                }
            })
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
