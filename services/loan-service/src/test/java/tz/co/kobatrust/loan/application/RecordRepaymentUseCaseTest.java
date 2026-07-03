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
import tz.co.kobatrust.loan.api.dto.request.RecordRepaymentRequest;
import tz.co.kobatrust.loan.application.usecase.RecordRepaymentUseCase;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.repository.LoanRepository;
import tz.co.kobatrust.loan.domain.value.LoanTerms;
import tz.co.kobatrust.loan.domain.value.Money;
import tz.co.kobatrust.loan.domain.value.PenaltyPolicy;

/**
 * Test for RecordRepaymentUseCase.
 */
@ExtendWith(MockitoExtension.class)
public class RecordRepaymentUseCaseTest {

    @Mock
    private LoanRepository loanRepository;

    @InjectMocks
    private RecordRepaymentUseCase recordRepaymentUseCase;

    /**
     * Test that a repayment is recorded and the outstanding balance is updated.
     */
    @Test
    public void recordRepaymentUpdatesOutstandingBalance() {
        UUID loanId = UUID.randomUUID();
        UUID borrowerId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        BigDecimal principal = BigDecimal.valueOf(500_000);
        BigDecimal repaymentAmount = BigDecimal.valueOf(100_000);

        LoanTerms terms = new LoanTerms(
            Money.of(principal),
            BigDecimal.valueOf(5.0),
            30,
            LocalDate.now(),
            LocalDate.now().plusDays(90)
        );
        PenaltyPolicy policy = new PenaltyPolicy(
            Money.of(BigDecimal.valueOf(5_000)),
            BigDecimal.valueOf(2.0)
        );

        Loan loan = Loan.reconstitute(
            loanId,
            borrowerId,
            groupId,
            terms,
            policy,
            Money.of(BigDecimal.ZERO),
            Money.of(BigDecimal.ZERO),
            Money.of(BigDecimal.ZERO),
            tz.co.kobatrust.loan.domain.value.LoanStatus.ACTIVE
        );

        RecordRepaymentRequest request = new RecordRepaymentRequest(
            loanId,
            repaymentAmount,
            "Regular payment"
        );

        when(loanRepository.save(any(Loan.class))).thenReturn(Mono.just(loan));
        when(loanRepository.findById(loanId))
            .thenReturn(Mono.just(Optional.of(loan)));

        StepVerifier.create(recordRepaymentUseCase.execute(request))
            .assertNext(response -> {
                assert response.loanId().equals(loanId);
                assert response.borrowerId().equals(borrowerId);
                assert response.amountRepaid().compareTo(repaymentAmount) == 0;
                assert response.newOutstandingBalance()
                    .compareTo(principal.subtract(repaymentAmount)) == 0;
                assert response.description().equals("Regular payment");
            })
            .verifyComplete();

        verify(loanRepository).save(any(Loan.class));
    }

    /**
     * Test that recording a repayment on a non-existent loan throws an error.
     */
    @Test
    public void recordRepaymentOnNonExistentLoanThrowsError() {
        UUID loanId = UUID.randomUUID();
        BigDecimal repaymentAmount = BigDecimal.valueOf(100_000);

        RecordRepaymentRequest request = new RecordRepaymentRequest(
            loanId,
            repaymentAmount,
            "Regular payment"
        );

        when(loanRepository.findById(loanId))
            .thenReturn(Mono.just(Optional.empty()));

        StepVerifier.create(recordRepaymentUseCase.execute(request))
            .expectError()
            .verify();
    }

    /**
     * Test that recording a repayment on a settled loan throws an error.
     */
    @Test
    public void recordRepaymentOnSettledLoanThrowsError() {
        UUID loanId = UUID.randomUUID();
        UUID borrowerId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        BigDecimal principal = BigDecimal.valueOf(500_000);
        BigDecimal repaymentAmount = BigDecimal.valueOf(100_000);

        LoanTerms terms = new LoanTerms(
            Money.of(principal),
            BigDecimal.valueOf(5.0),
            30,
            LocalDate.now(),
            LocalDate.now().plusDays(90)
        );
        PenaltyPolicy policy = new PenaltyPolicy(
            Money.of(BigDecimal.valueOf(5_000)),
            BigDecimal.valueOf(2.0)
        );

        Loan loan = Loan.reconstitute(
            loanId,
            borrowerId,
            groupId,
            terms,
            policy,
            Money.of(BigDecimal.ZERO),
            Money.of(BigDecimal.ZERO),
            Money.of(BigDecimal.ZERO),
            tz.co.kobatrust.loan.domain.value.LoanStatus.SETTLED
        );

        RecordRepaymentRequest request = new RecordRepaymentRequest(
            loanId,
            repaymentAmount,
            "Regular payment"
        );

        when(loanRepository.findById(loanId))
            .thenReturn(Mono.just(Optional.of(loan)));

        StepVerifier.create(recordRepaymentUseCase.execute(request))
            .expectError()
            .verify();
    }
}
