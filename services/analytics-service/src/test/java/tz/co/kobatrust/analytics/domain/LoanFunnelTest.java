package tz.co.kobatrust.analytics.domain;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analytics.domain.value.LoanFunnel;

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
        assertEquals(0.8, funnel.getApprovalRate());
    }

    @Test
    public void disbursementRate() {
        LoanFunnel funnel = LoanFunnel.of(10, 8, 6, LocalDateTime.now());
        assertEquals(0.75, funnel.getDisbursementRate());
    }

    @Test
    public void negativeCountsThrowException() {
        assertThrows(IllegalArgumentException.class,
            () -> LoanFunnel.of(-1, 5, 3, LocalDateTime.now()));
    }
}
