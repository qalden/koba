package tz.co.kobatrust.analytics.domain;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analytics.domain.value.Arrears;
import tz.co.kobatrust.analytics.domain.value.Money;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ArrearsTest {

    @Test
    public void arrearsCreation() {
        UUID memberId = UUID.randomUUID();
        Money outstanding = Money.of(BigDecimal.valueOf(5000));
        Arrears arrears = Arrears.of(memberId, outstanding, 2, 15);

        assertEquals(memberId, arrears.getMemberId());
        assertEquals(outstanding, arrears.getTotalOutstanding());
        assertEquals(2, arrears.getMemberArrearsCount());
        assertEquals(15, arrears.getMaxDaysOverdue());
        assertTrue(arrears.hasArrears());
    }

    @Test
    public void noArrearsWhenCountIsZero() {
        UUID memberId = UUID.randomUUID();
        Arrears arrears = Arrears.of(memberId, Money.zero(), 0, 0);
        assertFalse(arrears.hasArrears());
    }

    @Test
    public void inconsistentStateThrowsException() {
        UUID memberId = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class,
            () -> Arrears.of(memberId, Money.of(BigDecimal.valueOf(50000)), 0, 90));
    }
}
