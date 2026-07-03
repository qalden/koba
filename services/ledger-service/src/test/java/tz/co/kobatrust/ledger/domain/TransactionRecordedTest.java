package tz.co.kobatrust.ledger.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.ledger.domain.event.TransactionRecorded;
import tz.co.kobatrust.ledger.domain.value.Money;
import tz.co.kobatrust.ledger.domain.value.TransactionType;

public class TransactionRecordedTest {

    @Test
    public void transactionRecordedEventCapturesTransactionDetails() {
        UUID txnId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Money amount = Money.of(BigDecimal.valueOf(50_000));
        TransactionType type = TransactionType.CONTRIBUTION;

        TransactionRecorded event = new TransactionRecorded(txnId, memberId, groupId, amount, type);

        assertEquals(txnId, event.getTransactionId());
        assertEquals(memberId, event.getMemberId());
        assertEquals(groupId, event.getGroupId());
        assertEquals(amount, event.getAmount());
        assertEquals(type, event.getType());
    }

    @Test
    public void transactionRecordedEventHasCorrectType() {
        UUID txnId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Money amount = Money.of(BigDecimal.valueOf(100_000));

        TransactionRecorded event = new TransactionRecorded(
            txnId, memberId, groupId, amount, TransactionType.LOAN_DISBURSEMENT
        );

        assertEquals("TransactionRecorded", event.getEventType());
    }

    @Test
    public void transactionRecordedEventHasAggregateId() {
        UUID txnId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Money amount = Money.of(BigDecimal.valueOf(50_000));

        TransactionRecorded event = new TransactionRecorded(
            txnId, memberId, groupId, amount, TransactionType.CONTRIBUTION
        );

        assertEquals(txnId, event.getAggregateId());
        assertEquals("Transaction", event.getAggregateType());
    }
}
