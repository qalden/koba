package tz.co.kobatrust.loan.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.loan.domain.value.LoanStatus;

public class LoanStatusTest {

    @Test
    public void loanStatusActiveHasCorrectCode() {
        assertEquals("active", LoanStatus.ACTIVE.getCode());
    }

    @Test
    public void loanStatusOverdueHasCorrectCode() {
        assertEquals("overdue", LoanStatus.OVERDUE.getCode());
    }

    @Test
    public void loanStatusSettledHasCorrectCode() {
        assertEquals("settled", LoanStatus.SETTLED.getCode());
    }

    @Test
    public void fromCodeReturnsActiveStatus() {
        LoanStatus status = LoanStatus.fromCode("active");
        assertEquals(LoanStatus.ACTIVE, status);
    }

    @Test
    public void fromCodeReturnsOverdueStatus() {
        LoanStatus status = LoanStatus.fromCode("overdue");
        assertEquals(LoanStatus.OVERDUE, status);
    }

    @Test
    public void fromCodeReturnsSettledStatus() {
        LoanStatus status = LoanStatus.fromCode("settled");
        assertEquals(LoanStatus.SETTLED, status);
    }

    @Test
    public void fromCodeWithInvalidCodeThrowsException() {
        assertThrows(
            IllegalArgumentException.class,
            () -> LoanStatus.fromCode("invalid")
        );
    }

    @Test
    public void fromCodeWithNullThrowsException() {
        assertThrows(
            IllegalArgumentException.class,
            () -> LoanStatus.fromCode(null)
        );
    }
}
