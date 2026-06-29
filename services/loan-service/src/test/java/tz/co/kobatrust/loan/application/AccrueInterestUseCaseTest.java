package tz.co.kobatrust.loan.application;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tz.co.kobatrust.loan.api.dto.request.AccrueInterestRequest;
import tz.co.kobatrust.loan.application.usecase.AccrueInterestUseCase;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.repository.LoanRepository;
import tz.co.kobatrust.loan.domain.value.LoanTerms;
import tz.co.kobatrust.loan.domain.value.Money;
import tz.co.kobatrust.loan.domain.value.PenaltyPolicy;

@ExtendWith(MockitoExtension.class)
public class AccrueInterestUseCaseTest {

    @Mock
    private LoanRepository loanRepository;

    @InjectMocks
    private AccrueInterestUseCase accrueInterestUseCase;

    @Test
    public void accrueInterestUpdatesInterestDue() {
        LoanTerms terms = new LoanTerms(
            Money.of(BigDecimal.valueOf(500_000)),
            BigDecimal.valueOf(5.0),
            30,
            LocalDate.now(),
            LocalDate.now().plusDays(90)
        );
        Loan loan = Loan.createWithTerms(
            UUID.randomUUID(),
            UUID.randomUUID(),
            terms,
            new PenaltyPolicy(Money.of(BigDecimal.valueOf(5_000)), BigDecimal.valueOf(2.0))
        );
        UUID loanId = loan.getId();

        when(loanRepository.findById(loanId)).thenReturn(Mono.just(Optional.of(loan)));
        when(loanRepository.save(any(Loan.class))).thenReturn(Mono.empty());
        when(loanRepository.findById(loanId)).thenReturn(Mono.just(Optional.of(loan)));

        StepVerifier.create(accrueInterestUseCase.execute(new AccrueInterestRequest(loanId, 1)))
            .assertNext(response -> {
                assert response.totalInterestDue().compareTo(BigDecimal.ZERO) > 0;
            })
            .verifyComplete();
    }
}
