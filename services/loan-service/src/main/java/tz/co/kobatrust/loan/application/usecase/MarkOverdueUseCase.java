package tz.co.kobatrust.loan.application.usecase;

import java.time.LocalDate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.loan.api.dto.request.MarkOverdueRequest;
import tz.co.kobatrust.loan.api.dto.response.LoanResponse;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.repository.LoanRepository;

@Component
public class MarkOverdueUseCase {

    private final LoanRepository loanRepository;

    public MarkOverdueUseCase(LoanRepository loanRepository) {
        this.loanRepository = loanRepository;
    }

    public Mono<LoanResponse> execute(MarkOverdueRequest request) {
        return loanRepository.findById(request.id())
            .flatMap(optLoan -> {
                if (optLoan.isPresent()) {
                    Loan loan = optLoan.get();
                    loan.markOverdue(request.asOf());
                    return loanRepository.save(loan)
                        .then(loanRepository.findById(loan.getId()))
                        .flatMap(updatedOpt -> {
                            if (updatedOpt.isPresent()) {
                                return Mono.just(updatedOpt.get());
                            } else {
                                return Mono.error(new LoanNotFoundException("Loan not found after save"));
                            }
                        });
                } else {
                    return Mono.error(new LoanNotFoundException("Loan not found"));
                }
            })
            .map(this::toResponse);
    }

    private LoanResponse toResponse(Loan loan) {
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
