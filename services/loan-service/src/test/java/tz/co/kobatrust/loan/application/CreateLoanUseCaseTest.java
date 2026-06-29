package tz.co.kobatrust.loan.application;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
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
import tz.co.kobatrust.loan.api.dto.request.CreateLoanRequest;
import tz.co.kobatrust.loan.application.usecase.CreateLoanUseCase;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.repository.LoanRepository;
import tz.co.kobatrust.loan.domain.value.LoanStatus;
import tz.co.kobatrust.loan.domain.value.LoanTerms;
import tz.co.kobatrust.loan.domain.value.Money;
import tz.co.kobatrust.loan.domain.value.PenaltyPolicy;

@ExtendWith(MockitoExtension.class)
public class CreateLoanUseCaseTest {

    @Mock
    private LoanRepository loanRepository;

    @InjectMocks
    private CreateLoanUseCase createLoanUseCase;

    @Test
    public void createLoanPersistsAndReturnsResponse() {
        UUID borrowerId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        CreateLoanRequest request = new CreateLoanRequest(
            borrowerId,
            groupId,
            BigDecimal.valueOf(500_000),
            BigDecimal.valueOf(5.0),
            30,
            LocalDate.now(),
            LocalDate.now().plusDays(90),
            BigDecimal.valueOf(5_000),
            BigDecimal.valueOf(2.0)
        );

        LoanTerms terms = new LoanTerms(
            Money.of(BigDecimal.valueOf(500_000)),
            BigDecimal.valueOf(5.0),
            30,
            LocalDate.now(),
            LocalDate.now().plusDays(90)
        );
        PenaltyPolicy policy = new PenaltyPolicy(
            Money.of(BigDecimal.valueOf(5_000)),
            BigDecimal.valueOf(2.0)
        );
        Loan savedLoan = Loan.createWithTerms(borrowerId, groupId, terms, policy);

        when(loanRepository.save(any(Loan.class))).thenReturn(Mono.empty());
        when(loanRepository.findById(any(UUID.class)))
            .thenReturn(Mono.just(Optional.of(savedLoan)));

        StepVerifier.create(createLoanUseCase.execute(request))
            .assertNext(response -> {
                assert response.status().equals(LoanStatus.ACTIVE);
                assert response.borrowerId().equals(borrowerId);
                assert response.groupId().equals(groupId);
            })
            .verifyComplete();

        verify(loanRepository).save(any(Loan.class));
    }
}
