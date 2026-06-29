package tz.co.kobatrust.loan.application.usecase;

import java.time.LocalDate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.loan.api.dto.request.GetLoanRequest;
import tz.co.kobatrust.loan.api.dto.response.LoanResponse;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.repository.LoanRepository;

@Component
public class GetLoanUseCase {

    private final LoanRepository loanRepository;

    public GetLoanUseCase(LoanRepository loanRepository) {
        this.loanRepository = loanRepository;
    }

    public Mono<LoanResponse> execute(GetLoanRequest request) {
        return loanRepository.findById(request.id())
            .flatMap(optLoan -> {
                if (optLoan.isPresent()) {
                    return Mono.just(optLoan.get());
                } else {
                    return Mono.error(new LoanNotFoundException("Loan not found: " + request.id()));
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
