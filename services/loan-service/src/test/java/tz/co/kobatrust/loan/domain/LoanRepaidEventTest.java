package tz.co.kobatrust.loan.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.loan.domain.event.LoanRepaid;
import tz.co.kobatrust.loan.domain.value.Money;

public class LoanRepaidEventTest {

    @Test
    public void loanRepaidEventCapturesDetails() {
        UUID loanId = UUID.randomUUID();
        UUID borrowerId = UUID.randomUUID();
        Money amount = Money.of(BigDecimal.valueOf(100_000));

        LoanRepaid event = new LoanRepaid(loanId, borrowerId, amount);

        assertEquals(loanId, event.getLoanId());
        assertEquals(borrowerId, event.getBorrowerId());
        assertEquals(amount, event.getAmount());
    }

    @Test
    public void loanRepaidEventHasCorrectEventType() {
        LoanRepaid event = new LoanRepaid(
            UUID.randomUUID(),
            UUID.randomUUID(),
            Money.of(BigDecimal.valueOf(100_000))
        );

        assertEquals("LoanRepaid", event.getEventType());
    }

    @Test
    public void loanRepaidEventHasAggregateId() {
        UUID loanId = UUID.randomUUID();
        LoanRepaid event = new LoanRepaid(
            loanId,
            UUID.randomUUID(),
            Money.of(BigDecimal.valueOf(100_000))
        );

        assertEquals(loanId, event.getAggregateId());
    }

    @Test
    public void loanRepaidEventHasAggregateType() {
        LoanRepaid event = new LoanRepaid(
            UUID.randomUUID(),
            UUID.randomUUID(),
            Money.of(BigDecimal.valueOf(100_000))
        );

        assertEquals("Loan", event.getAggregateType());
    }

    @Test
    public void loanRepaidEventHasOccurrenceTimestamp() {
        LoanRepaid event = new LoanRepaid(
            UUID.randomUUID(),
            UUID.randomUUID(),
            Money.of(BigDecimal.valueOf(100_000))
        );

        assertNotNull(event.getOccurredAt());
    }
}
