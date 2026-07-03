package tz.co.kobatrust.loan.application.usecase;

import java.time.LocalDateTime;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.loan.api.dto.request.RecordRepaymentRequest;
import tz.co.kobatrust.loan.api.dto.response.RepaymentResponse;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.exception.LoanNotFoundException;
import tz.co.kobatrust.loan.domain.repository.LoanRepository;
import tz.co.kobatrust.loan.domain.value.Money;

/**
 * Use case for recording a loan repayment.
 */
@Component
public final class RecordRepaymentUseCase {

    /** Repository for loan persistence. */
    private final LoanRepository loanRepository;

    /**
     * Constructs a new RecordRepaymentUseCase with the required repository.
     *
     * @param loanRepository the loan repository
     */
    @SuppressWarnings("checkstyle:HiddenField")
    public RecordRepaymentUseCase(final LoanRepository loanRepository) {
        this.loanRepository = loanRepository;
    }

    /**
     * Executes the record repayment use case.
     *
     * @param request the record repayment request
     * @return a Mono with the repayment response
     */
    public Mono<RepaymentResponse> execute(
            final RecordRepaymentRequest request) {
        return loanRepository.findById(request.id())
            .flatMap(optLoan -> {
                if (optLoan.isPresent()) {
                    Loan loan = optLoan.get();
                    Money repaymentAmount = Money.of(request.amount());
                    loan.recordRepayment(repaymentAmount);
                    return loanRepository.save(loan)
                        .then(loanRepository.findById(loan.getId()))
                        .flatMap(updatedOpt -> {
                            if (updatedOpt.isPresent()) {
                                return Mono.just(updatedOpt.get());
                            } else {
                                String msg = "Loan not found after save";
                                return Mono.error(
                                    new LoanNotFoundException(msg));
                            }
                        });
                } else {
                    String msg = "Loan not found: " + request.id();
                    return Mono.error(new LoanNotFoundException(msg));
                }
            })
            .map(loan -> toResponse(loan, request));
    }

    /**
     * Converts a Loan aggregate to a RepaymentResponse DTO.
     *
     * @param loan the loan aggregate
     * @param request the original request
     * @return the repayment response
     */
    private RepaymentResponse toResponse(
            final Loan loan,
            final RecordRepaymentRequest request) {
        return new RepaymentResponse(
            loan.getId(),
            loan.getBorrowerId(),
            request.amount(),
            LocalDateTime.now(),
            loan.getOutstandingBalance().getAmount(),
            request.description()
        );
    }
}
