package tz.co.kobatrust.loan.application.usecase;

import java.time.LocalDate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.loan.api.dto.request.AccrueInterestRequest;
import tz.co.kobatrust.loan.api.dto.response.LoanResponse;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.exception.LoanNotFoundException;
import tz.co.kobatrust.loan.domain.repository.LoanRepository;

@Component
public final class AccrueInterestUseCase {

    /** Repository for loan persistence. */
    private final LoanRepository loanRepository;

    /**
     * Constructs a new AccrueInterestUseCase with the required repository.
     *
     * @param loanRepository the loan repository
     */
    // CHECKSTYLE.OFF: HiddenField
    public AccrueInterestUseCase(final LoanRepository loanRepository) {
        this.loanRepository = loanRepository;
    }
    // CHECKSTYLE.ON: HiddenField

    /**
     * Executes the accrue interest use case.
     *
     * @param request the accrue interest request
     * @return a Mono with the updated loan response
     */
    public Mono<LoanResponse> execute(final AccrueInterestRequest request) {
        return loanRepository.findById(request.id())
            .flatMap(optLoan -> {
                if (optLoan.isPresent()) {
                    Loan loan = optLoan.get();
                    loan.accrueInterestForCycle(request.cycle());
                    return loanRepository.save(loan)
                        .then(loanRepository.findById(loan.getId()))
                        .flatMap(updatedOpt -> {
                            if (updatedOpt.isPresent()) {
                                return Mono.just(updatedOpt.get());
                            } else {
                                String msg = "Loan not found after save";
                                return Mono.error(new LoanNotFoundException(
                                    msg));
                            }
                        });
                } else {
                    String msg = "Loan not found";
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
