package tz.co.kobatrust.ledger.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.ledger.domain.event.TransactionSettled;
import tz.co.kobatrust.ledger.domain.value.Money;

public class TransactionSettledTest {

    @Test
    public void transactionSettledEventCapturesTransactionDetails() {
        UUID txnId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Money amount = Money.of(BigDecimal.valueOf(50_000));

        TransactionSettled event = new TransactionSettled(txnId, groupId, amount);

        assertEquals(txnId, event.getTransactionId());
        assertEquals(groupId, event.getGroupId());
        assertEquals(amount, event.getAmount());
    }

    @Test
    public void transactionSettledEventHasCorrectType() {
        UUID txnId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Money amount = Money.of(BigDecimal.valueOf(100_000));

        TransactionSettled event = new TransactionSettled(txnId, groupId, amount);

        assertEquals("TransactionSettled", event.getEventType());
        assertEquals(txnId, event.getAggregateId());
        assertEquals("Transaction", event.getAggregateType());
    }
}
