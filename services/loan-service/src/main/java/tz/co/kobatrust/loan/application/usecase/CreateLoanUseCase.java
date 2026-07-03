package tz.co.kobatrust.loan.application.usecase;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.loan.api.dto.request.CreateLoanRequest;
import tz.co.kobatrust.loan.api.dto.response.LoanResponse;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.exception.LoanNotFoundException;
import tz.co.kobatrust.loan.domain.repository.LoanRepository;
import tz.co.kobatrust.loan.domain.value.LoanTerms;
import tz.co.kobatrust.loan.domain.value.Money;
import tz.co.kobatrust.loan.domain.value.PenaltyPolicy;

@Component
public final class CreateLoanUseCase {

    /** Repository for loan persistence. */
    private final LoanRepository loanRepository;

    /**
     * Constructs a new CreateLoanUseCase with the required repository.
     *
     * @param loanRepository the loan repository
     */
    public CreateLoanUseCase(
            // CHECKSTYLE.OFF: HiddenField
            final LoanRepository loanRepository
            // CHECKSTYLE.ON: HiddenField
    ) {
        this.loanRepository = loanRepository;
    }

    /**
     * Executes the create loan use case.
     *
     * @param request the create loan request
     * @return a Mono with the created loan response
     */
    public Mono<LoanResponse> execute(final CreateLoanRequest request) {
        LoanTerms terms = new LoanTerms(
            Money.of(request.principal()),
            request.interestRatePercent(),
            request.cycleDays(),
            request.disbursementDate(),
            request.endDate()
        );
        PenaltyPolicy policy = new PenaltyPolicy(
            Money.of(request.penaltyFlatFee()),
            request.penaltyPercentage()
        );

        Loan loan = Loan.createWithTerms(
            request.borrowerId(),
            request.groupId(),
            terms,
            policy
        );

        return loanRepository.save(loan)
            .then(loanRepository.findById(loan.getId()))
            .flatMap(optLoan -> {
                if (optLoan.isPresent()) {
                    return Mono.just(optLoan.get());
                } else {
                    String msg = "Loan not found after creation";
                    return Mono.error(new LoanNotFoundException(msg));
                }
            })
            .map(this::toResponse);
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
            loan.getDaysOverdue(java.time.LocalDate.now())
        );
    }
}
