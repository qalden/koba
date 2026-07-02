package tz.co.kobatrust.loan.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.event.LoanRepaid;
import tz.co.kobatrust.loan.domain.value.LoanTerms;
import tz.co.kobatrust.loan.domain.value.Money;
import tz.co.kobatrust.loan.domain.value.PenaltyPolicy;

public class LoanRepaymentTest {

    private static final UUID BORROWER_ID = UUID.randomUUID();
    private static final UUID GROUP_ID = UUID.randomUUID();

    @Test
    public void recordRepaymentIncreasesTotalRepaid() {
        Loan loan = createActiveLoan();
        Money repaymentAmount = Money.of(BigDecimal.valueOf(100_000));

        loan.recordRepayment(repaymentAmount);

        assertEquals(repaymentAmount, loan.getTotalRepaid());
    }

    @Test
    public void recordRepaymentEmitsLoanRepaidEvent() {
        Loan loan = createActiveLoan();
        Money repaymentAmount = Money.of(BigDecimal.valueOf(100_000));

        loan.recordRepayment(repaymentAmount);

        assertTrue(loan.getDomainEvents().stream()
            .anyMatch(event -> event instanceof LoanRepaid));
    }

    @Test
    public void recordMultipleRepaymentsCumulative() {
        Loan loan = createActiveLoan();
        Money first = Money.of(BigDecimal.valueOf(100_000));
        Money second = Money.of(BigDecimal.valueOf(50_000));

        loan.recordRepayment(first);
        loan.recordRepayment(second);

        assertEquals(Money.of(BigDecimal.valueOf(150_000)), loan.getTotalRepaid());
    }

    @Test
    public void recordRepaymentOnSettledLoanThrowsException() {
        Loan loan = createActiveLoan();
        loan.settle(LocalDate.now());

        assertThrows(
            IllegalStateException.class,
            () -> loan.recordRepayment(Money.of(BigDecimal.valueOf(100_000)))
        );
    }

    @Test
    public void recordNegativeRepaymentThrowsException() {
        Loan loan = createActiveLoan();

        assertThrows(
            IllegalArgumentException.class,
            () -> loan.recordRepayment(Money.of(BigDecimal.valueOf(-100_000)))
        );
    }

    @Test
    public void recordNullRepaymentThrowsException() {
        Loan loan = createActiveLoan();

        assertThrows(
            IllegalArgumentException.class,
            () -> loan.recordRepayment(null)
        );
    }

    @Test
    public void getOutstandingBalanceDecreasesWithRepayments() {
        Loan loan = createActiveLoan();
        Money originalBalance = loan.getOutstandingBalance();
        Money repayment = Money.of(BigDecimal.valueOf(100_000));

        loan.recordRepayment(repayment);

        Money newBalance = loan.getOutstandingBalance();
        assertEquals(originalBalance.subtract(repayment), newBalance);
    }

    private Loan createActiveLoan() {
        LoanTerms terms =
            new LoanTerms(
                Money.of(BigDecimal.valueOf(500_000)),
                BigDecimal.valueOf(5.0),
                30,
                LocalDate.now(),
                LocalDate.now().plusDays(90)
            );
        PenaltyPolicy policy = new PenaltyPolicy(Money.of(BigDecimal.valueOf(5_000)), BigDecimal.valueOf(2.0));
        return Loan.createWithTerms(BORROWER_ID, GROUP_ID, terms, policy);
    }
}
