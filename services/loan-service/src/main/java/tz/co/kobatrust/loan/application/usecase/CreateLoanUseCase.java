package tz.co.kobatrust.loan.application.usecase;

import java.math.BigDecimal;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.loan.api.dto.request.CreateLoanRequest;
import tz.co.kobatrust.loan.api.dto.response.LoanResponse;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.repository.LoanRepository;
import tz.co.kobatrust.loan.domain.value.LoanTerms;
import tz.co.kobatrust.loan.domain.value.Money;
import tz.co.kobatrust.loan.domain.value.PenaltyPolicy;

@Component
public class CreateLoanUseCase {

    private final LoanRepository loanRepository;

    public CreateLoanUseCase(LoanRepository loanRepository) {
        this.loanRepository = loanRepository;
    }

    public Mono<LoanResponse> execute(CreateLoanRequest request) {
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
                    return Mono.error(new LoanNotFoundException("Loan not found after creation"));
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
            loan.getDaysOverdue(java.time.LocalDate.now())
        );
    }
}
