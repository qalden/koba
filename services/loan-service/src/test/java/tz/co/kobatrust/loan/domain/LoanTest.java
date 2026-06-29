package tz.co.kobatrust.loan.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.event.LoanCreated;
import tz.co.kobatrust.loan.domain.value.LoanStatus;
import tz.co.kobatrust.loan.domain.value.LoanTerms;
import tz.co.kobatrust.loan.domain.value.Money;
import tz.co.kobatrust.loan.domain.value.PenaltyPolicy;

public class LoanTest {

    private static final UUID BORROWER_ID = UUID.randomUUID();
    private static final UUID GROUP_ID = UUID.randomUUID();

    @Test
    public void createLoanWithTermsSucceeds() {
        LoanTerms terms =
            new LoanTerms(
                Money.of(BigDecimal.valueOf(500_000)),
                BigDecimal.valueOf(5.0),
                30,
                LocalDate.now(),
                LocalDate.now().plusDays(90)
            );
        PenaltyPolicy policy = new PenaltyPolicy(Money.of(BigDecimal.valueOf(5_000)), BigDecimal.valueOf(2.0));

        Loan loan = Loan.createWithTerms(BORROWER_ID, GROUP_ID, terms, policy);

        assertNotNull(loan.getId());
        assertEquals(BORROWER_ID, loan.getBorrowerId());
        assertEquals(GROUP_ID, loan.getGroupId());
        assertEquals(LoanStatus.ACTIVE, loan.getStatus());
    }

    @Test
    public void createLoanEmitsLoanCreatedEvent() {
        LoanTerms terms =
            new LoanTerms(
                Money.of(BigDecimal.valueOf(500_000)),
                BigDecimal.valueOf(5.0),
                30,
                LocalDate.now(),
                LocalDate.now().plusDays(90)
            );
        PenaltyPolicy policy = new PenaltyPolicy(Money.of(BigDecimal.valueOf(5_000)), BigDecimal.valueOf(2.0));

        Loan loan = Loan.createWithTerms(BORROWER_ID, GROUP_ID, terms, policy);

        assertEquals(1, loan.getDomainEvents().size());
        assertTrue(loan.getDomainEvents().get(0) instanceof LoanCreated);
    }

    @Test
    public void accrueInterestIncreasesTotalDue() {
        Loan loan = createActiveLoan();

        loan.accrueInterestForCycle(1);

        assertTrue(loan.getTotalInterestDue().isPositive());
        assertEquals(0, BigDecimal.valueOf(25_000.00).compareTo(loan.getTotalInterestDue().getAmount()));
    }

    @Test
    public void accrueInterestMultipleCyclesAccumulates() {
        Loan loan = createActiveLoan();

        loan.accrueInterestForCycle(1);
        loan.accrueInterestForCycle(2);

        assertEquals(0, BigDecimal.valueOf(50_000.00).compareTo(loan.getTotalInterestDue().getAmount()));
    }

    @Test
    public void accrueInterestOnSettledLoanThrowsException() {
        Loan loan = createActiveLoan();
        loan.settle(LocalDate.now());

        assertThrows(IllegalStateException.class, () -> loan.accrueInterestForCycle(1));
    }

    @Test
    public void markOverdueChangesStatus() {
        Loan loan = createActiveLoan();
        LocalDate afterEnd = loan.getTerms().getEndDate().plusDays(1);

        loan.markOverdue(afterEnd);

        assertEquals(LoanStatus.OVERDUE, loan.getStatus());
    }

    @Test
    public void markOverdueCalculatesPenalties() {
        Loan loan = createActiveLoan();
        LocalDate afterEnd = loan.getTerms().getEndDate().plusDays(5);

        loan.markOverdue(afterEnd);

        assertTrue(loan.getTotalPenaltiesDue().isPositive());
    }

    @Test
    public void markOverdueIdempotent() {
        Loan loan = createActiveLoan();
        LocalDate afterEnd = loan.getTerms().getEndDate().plusDays(5);

        loan.markOverdue(afterEnd);
        Money firstPenalties = loan.getTotalPenaltiesDue();

        loan.markOverdue(afterEnd.plusDays(1));
        Money secondPenalties = loan.getTotalPenaltiesDue();

        assertEquals(firstPenalties, secondPenalties);
    }

    @Test
    public void settleLoanChangesStatus() {
        Loan loan = createActiveLoan();

        loan.settle(LocalDate.now());

        assertEquals(LoanStatus.SETTLED, loan.getStatus());
    }

    @Test
    public void settleSettledLoanIsIdempotent() {
        Loan loan = createActiveLoan();
        loan.settle(LocalDate.now());

        loan.settle(LocalDate.now());

        assertEquals(LoanStatus.SETTLED, loan.getStatus());
    }

    @Test
    public void getDaysOverdueReturnsCorrectCount() {
        Loan loan = createActiveLoan();
        LocalDate checkDate = loan.getTerms().getEndDate().plusDays(5);

        int daysOverdue = loan.getDaysOverdue(checkDate);

        assertEquals(5, daysOverdue);
    }

    @Test
    public void getDaysOverdueReturnsZeroBeforeEnd() {
        Loan loan = createActiveLoan();
        LocalDate checkDate = loan.getTerms().getEndDate().minusDays(5);

        int daysOverdue = loan.getDaysOverdue(checkDate);

        assertEquals(0, daysOverdue);
    }

    @Test
    public void getOutstandingBalanceReturnsUnrepaidPrincipal() {
        Loan loan = createActiveLoan();

        Money outstanding = loan.getOutstandingBalance();

        assertEquals(Money.of(BigDecimal.valueOf(500_000)), outstanding);
    }

    @Test
    public void getTotalDueIncludesPrincipalInterestAndPenalties() {
        Loan loan = createActiveLoan();
        loan.accrueInterestForCycle(1);
        LocalDate afterEnd = loan.getTerms().getEndDate().plusDays(5);
        loan.markOverdue(afterEnd);

        Money totalDue = loan.getTotalDue();

        assertTrue(totalDue.getAmount().compareTo(loan.getTerms().getPrincipal().getAmount()) > 0);
    }

    @Test
    public void reconstituteLoanRecoverState() {
        UUID loanId = UUID.randomUUID();
        LoanTerms terms =
            new LoanTerms(
                Money.of(BigDecimal.valueOf(500_000)),
                BigDecimal.valueOf(5.0),
                30,
                LocalDate.now(),
                LocalDate.now().plusDays(90)
            );
        PenaltyPolicy policy = new PenaltyPolicy(Money.of(BigDecimal.valueOf(5_000)), BigDecimal.valueOf(2.0));

        Loan reconstructed =
            Loan.reconstitute(
                loanId,
                BORROWER_ID,
                GROUP_ID,
                terms,
                policy,
                Money.of(BigDecimal.valueOf(25_000)),
                Money.of(BigDecimal.valueOf(10_000)),
                Money.of(BigDecimal.valueOf(100_000)),
                LoanStatus.OVERDUE
            );

        assertEquals(loanId, reconstructed.getId());
        assertEquals(LoanStatus.OVERDUE, reconstructed.getStatus());
        assertEquals(0, BigDecimal.valueOf(25_000).compareTo(reconstructed.getTotalInterestDue().getAmount()));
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
