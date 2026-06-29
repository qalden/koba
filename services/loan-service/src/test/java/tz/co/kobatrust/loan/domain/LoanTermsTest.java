package tz.co.kobatrust.loan.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.loan.domain.value.LoanTerms;
import tz.co.kobatrust.loan.domain.value.Money;

public class LoanTermsTest {

    @Test
    public void loanTermsRejectNegativePrincipal() {
        assertThrows(
            IllegalArgumentException.class,
            () ->
                new LoanTerms(
                    Money.of(BigDecimal.valueOf(-100_000)),
                    BigDecimal.valueOf(5.0),
                    30,
                    LocalDate.now(),
                    LocalDate.now().plusDays(90)
                )
        );
    }

    @Test
    public void loanTermsRejectZeroInterestRate() {
        assertThrows(
            IllegalArgumentException.class,
            () ->
                new LoanTerms(
                    Money.of(BigDecimal.valueOf(100_000)),
                    BigDecimal.ZERO,
                    30,
                    LocalDate.now(),
                    LocalDate.now().plusDays(90)
                )
        );
    }

    @Test
    public void loanTermsRejectNegativeInterestRate() {
        assertThrows(
            IllegalArgumentException.class,
            () ->
                new LoanTerms(
                    Money.of(BigDecimal.valueOf(100_000)),
                    BigDecimal.valueOf(-5.0),
                    30,
                    LocalDate.now(),
                    LocalDate.now().plusDays(90)
                )
        );
    }

    @Test
    public void loanTermsRejectZeroCycleDays() {
        assertThrows(
            IllegalArgumentException.class,
            () ->
                new LoanTerms(
                    Money.of(BigDecimal.valueOf(100_000)),
                    BigDecimal.valueOf(5.0),
                    0,
                    LocalDate.now(),
                    LocalDate.now().plusDays(90)
                )
        );
    }

    @Test
    public void loanTermsRejectEndDateBeforeDisbursement() {
        assertThrows(
            IllegalArgumentException.class,
            () ->
                new LoanTerms(
                    Money.of(BigDecimal.valueOf(100_000)),
                    BigDecimal.valueOf(5.0),
                    30,
                    LocalDate.of(2026, 8, 30),
                    LocalDate.of(2026, 6, 1)
                )
        );
    }

    @Test
    public void daysOverdueCalculatedCorrectly() {
        LocalDate disbursement = LocalDate.of(2026, 6, 1);
        LocalDate endDate = LocalDate.of(2026, 8, 30);
        LoanTerms terms =
            new LoanTerms(
                Money.of(BigDecimal.valueOf(100_000)),
                BigDecimal.valueOf(5.0),
                30,
                disbursement,
                endDate
            );

        LocalDate checkDate = LocalDate.of(2026, 9, 5);
        int daysOverdue = terms.daysOverdue(checkDate);

        assertEquals(6, daysOverdue);
    }

    @Test
    public void daysOverdueReturnsZeroBeforeEndDate() {
        LocalDate disbursement = LocalDate.of(2026, 6, 1);
        LocalDate endDate = LocalDate.of(2026, 8, 30);
        LoanTerms terms =
            new LoanTerms(
                Money.of(BigDecimal.valueOf(100_000)),
                BigDecimal.valueOf(5.0),
                30,
                disbursement,
                endDate
            );

        LocalDate checkDate = LocalDate.of(2026, 8, 15);
        int daysOverdue = terms.daysOverdue(checkDate);

        assertEquals(0, daysOverdue);
    }

    @Test
    public void isOverdueReturnsTrueAfterEndDate() {
        LocalDate disbursement = LocalDate.of(2026, 6, 1);
        LocalDate endDate = LocalDate.of(2026, 8, 30);
        LoanTerms terms =
            new LoanTerms(
                Money.of(BigDecimal.valueOf(100_000)),
                BigDecimal.valueOf(5.0),
                30,
                disbursement,
                endDate
            );

        LocalDate checkDate = LocalDate.of(2026, 9, 1);
        assertTrue(terms.isOverdue(checkDate));
    }

    @Test
    public void isOverdueReturnsFalseBeforeEndDate() {
        LocalDate disbursement = LocalDate.of(2026, 6, 1);
        LocalDate endDate = LocalDate.of(2026, 8, 30);
        LoanTerms terms =
            new LoanTerms(
                Money.of(BigDecimal.valueOf(100_000)),
                BigDecimal.valueOf(5.0),
                30,
                disbursement,
                endDate
            );

        LocalDate checkDate = LocalDate.of(2026, 8, 15);
        assertFalse(terms.isOverdue(checkDate));
    }

    @Test
    public void calculateMonthlyInterestComputes5Percent() {
        LoanTerms terms =
            new LoanTerms(
                Money.of(BigDecimal.valueOf(1000)),
                BigDecimal.valueOf(5.0),
                30,
                LocalDate.now(),
                LocalDate.now().plusDays(90)
            );

        Money monthlyInterest = terms.calculateMonthlyInterest();
        assertEquals(0, BigDecimal.valueOf(50.00).compareTo(monthlyInterest.getAmount()));
    }
}
