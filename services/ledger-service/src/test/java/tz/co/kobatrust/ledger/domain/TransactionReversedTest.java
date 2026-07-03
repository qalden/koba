package tz.co.kobatrust.ledger.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.ledger.domain.event.TransactionReversed;
import tz.co.kobatrust.ledger.domain.value.Money;

public class TransactionReversedTest {

    @Test
    public void transactionReversedEventCapturesTransactionDetails() {
        UUID txnId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Money amount = Money.of(BigDecimal.valueOf(50_000));
        String reason = "data entry error";

        TransactionReversed event = new TransactionReversed(txnId, groupId, amount, reason);

        assertEquals(txnId, event.getTransactionId());
        assertEquals(groupId, event.getGroupId());
        assertEquals(amount, event.getAmount());
        assertEquals(reason, event.getReason());
    }

    @Test
    public void transactionReversedEventHasCorrectType() {
        UUID txnId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Money amount = Money.of(BigDecimal.valueOf(100_000));
        String reason = "duplicate transaction";

        TransactionReversed event = new TransactionReversed(txnId, groupId, amount, reason);

        assertEquals("TransactionReversed", event.getEventType());
        assertEquals(txnId, event.getAggregateId());
        assertEquals("Transaction", event.getAggregateType());
    }

    @Test
    public void transactionReversedEventTracksReason() {
        UUID txnId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Money amount = Money.of(BigDecimal.valueOf(75_000));
        String reason = "member requested refund";

        TransactionReversed event = new TransactionReversed(txnId, groupId, amount, reason);

        assertTrue(event.getReason().contains("refund"));
    }
}
