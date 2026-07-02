package tz.co.kobatrust.loan.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.loan.domain.event.LoanSettled;

public class LoanSettledEventTest {

    @Test
    public void loanSettledEventCapturesDetails() {
        UUID loanId = UUID.randomUUID();
        UUID borrowerId = UUID.randomUUID();
        LocalDate settledAt = LocalDate.now();

        LoanSettled event = new LoanSettled(loanId, borrowerId, settledAt);

        assertEquals(loanId, event.getLoanId());
        assertEquals(borrowerId, event.getBorrowerId());
        assertEquals(settledAt, event.getSettledAt());
    }

    @Test
    public void loanSettledEventHasCorrectEventType() {
        LoanSettled event = new LoanSettled(
            UUID.randomUUID(),
            UUID.randomUUID(),
            LocalDate.now()
        );

        assertEquals("LoanSettled", event.getEventType());
    }

    @Test
    public void loanSettledEventHasAggregateId() {
        UUID loanId = UUID.randomUUID();
        LoanSettled event = new LoanSettled(
            loanId,
            UUID.randomUUID(),
            LocalDate.now()
        );

        assertEquals(loanId, event.getAggregateId());
    }

    @Test
    public void loanSettledEventHasAggregateType() {
        LoanSettled event = new LoanSettled(
            UUID.randomUUID(),
            UUID.randomUUID(),
            LocalDate.now()
        );

        assertEquals("Loan", event.getAggregateType());
    }

    @Test
    public void loanSettledEventHasOccurrenceTimestamp() {
        LoanSettled event = new LoanSettled(
            UUID.randomUUID(),
            UUID.randomUUID(),
            LocalDate.now()
        );

        assertNotNull(event.getOccurredAt());
    }
}
