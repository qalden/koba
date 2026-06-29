package tz.co.kobatrust.loan.application;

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
import tz.co.kobatrust.loan.api.dto.request.GetLoanRequest;
import tz.co.kobatrust.loan.application.usecase.GetLoanUseCase;
import tz.co.kobatrust.loan.application.usecase.LoanNotFoundException;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.repository.LoanRepository;
import tz.co.kobatrust.loan.domain.value.LoanTerms;
import tz.co.kobatrust.loan.domain.value.Money;
import tz.co.kobatrust.loan.domain.value.PenaltyPolicy;

@ExtendWith(MockitoExtension.class)
public class GetLoanUseCaseTest {

    @Mock
    private LoanRepository loanRepository;

    @InjectMocks
    private GetLoanUseCase getLoanUseCase;

    @Test
    public void getLoanReturnsResponseWhenFound() {
        UUID loanId = UUID.randomUUID();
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

        when(loanRepository.findById(loanId)).thenReturn(Mono.just(Optional.of(loan)));

        StepVerifier.create(getLoanUseCase.execute(new GetLoanRequest(loanId)))
            .assertNext(response -> {
                assert response.id().equals(loan.getId());
            })
            .verifyComplete();
    }

    @Test
    public void getLoanThrowsExceptionWhenNotFound() {
        UUID loanId = UUID.randomUUID();
        when(loanRepository.findById(loanId)).thenReturn(Mono.just(Optional.empty()));

        StepVerifier.create(getLoanUseCase.execute(new GetLoanRequest(loanId)))
            .expectError(LoanNotFoundException.class)
            .verify();
    }
}
