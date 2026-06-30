package tz.co.kobatrust.analytics.domain;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analytics.domain.value.LoanFunnel;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

public class LoanFunnelTest {

    @Test
    public void loanFunnelCreation() {
        LocalDateTime now = LocalDateTime.now();
        LoanFunnel funnel = LoanFunnel.of(10, 8, 6, now);
        assertEquals(10, funnel.getRequestedCount());
        assertEquals(8, funnel.getApprovedCount());
        assertEquals(6, funnel.getDisbursedCount());
    }

    @Test
    public void approvalRate() {
        LoanFunnel funnel = LoanFunnel.of(10, 8, 6, LocalDateTime.now());
        assertEquals(0, funnel.getApprovalRate().compareTo(new BigDecimal("0.8000")));
    }

    @Test
    public void disbursementRate() {
        LoanFunnel funnel = LoanFunnel.of(10, 8, 6, LocalDateTime.now());
        assertEquals(0, funnel.getDisbursementRate().compareTo(new BigDecimal("0.7500")));
    }

    @Test
    public void negativeCountsThrowException() {
        assertThrows(IllegalArgumentException.class,
            () -> LoanFunnel.of(-1, 5, 3, LocalDateTime.now()));
    }

    @Test
    public void approvedCountCannotExceedRequested() {
        assertThrows(IllegalArgumentException.class,
            () -> LoanFunnel.of(5, 10, 3, LocalDateTime.now()));
    }

    @Test
    public void disbursedCountCannotExceedApproved() {
        assertThrows(IllegalArgumentException.class,
            () -> LoanFunnel.of(10, 8, 9, LocalDateTime.now()));
    }

    @Test
    public void approvalRateIsZeroWhenNoLoansRequested() {
        LoanFunnel funnel = LoanFunnel.of(0, 0, 0, LocalDateTime.now());
        assertEquals(BigDecimal.ZERO, funnel.getApprovalRate());
    }

    @Test
    public void disbursementRateIsZeroWhenNoLoansApproved() {
        LoanFunnel funnel = LoanFunnel.of(5, 0, 0, LocalDateTime.now());
        assertEquals(BigDecimal.ZERO, funnel.getDisbursementRate());
    }
}
