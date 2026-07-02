package tz.co.kobatrust.ledger.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.ledger.domain.aggregate.Transaction;
import tz.co.kobatrust.ledger.domain.event.TransactionReversed;
import tz.co.kobatrust.ledger.domain.value.Money;
import tz.co.kobatrust.ledger.domain.value.TransactionStatus;
import tz.co.kobatrust.ledger.domain.value.TransactionType;

public class TransactionTest {

    @Test
    public void recordTransactionCreatesWithRecordedStatus() {
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Money amount = Money.of(BigDecimal.valueOf(50_000));

        Transaction txn = Transaction.record(memberId, groupId, amount, TransactionType.CONTRIBUTION);

        assertEquals(memberId, txn.getMemberId());
        assertEquals(groupId, txn.getGroupId());
        assertEquals(amount, txn.getAmount());
        assertEquals(TransactionType.CONTRIBUTION, txn.getType());
        assertEquals(TransactionStatus.RECORDED, txn.getStatus());
    }

    @Test
    public void recordTransactionEmitsEvent() {
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Money amount = Money.of(BigDecimal.valueOf(100_000));

        Transaction txn = Transaction.record(memberId, groupId, amount, TransactionType.LOAN_DISBURSEMENT);

        assertEquals(1, txn.getDomainEvents().size());
        assertEquals("TransactionRecorded", txn.getDomainEvents().get(0).getEventType());
    }

    @Test
    public void recordTransactionRejectsNegativeAmount() {
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Money negativeAmount = Money.of(BigDecimal.valueOf(-50_000));

        assertThrows(IllegalArgumentException.class,
            () -> Transaction.record(memberId, groupId, negativeAmount, TransactionType.CONTRIBUTION));
    }

    @Test
    public void recordTransactionRejectsZeroAmount() {
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Money zeroAmount = Money.of(BigDecimal.ZERO);

        assertThrows(IllegalArgumentException.class,
            () -> Transaction.record(memberId, groupId, zeroAmount, TransactionType.INTEREST_ACCRUAL));
    }

    @Test
    public void testSettleTransitionsRecordedToSettled() {
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Transaction txn = Transaction.record(memberId, groupId, Money.of(BigDecimal.valueOf(1000)), TransactionType.CONTRIBUTION);

        txn.settle();

        assertEquals(TransactionStatus.SETTLED, txn.getStatus());
        assertEquals(2, txn.getDomainEvents().size());
        assertEquals("TransactionRecorded", txn.getDomainEvents().get(0).getEventType());
        assertEquals("TransactionSettled", txn.getDomainEvents().get(1).getEventType());
    }

    @Test
    public void testSettleFromSettledThrowsException() {
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Transaction txn = Transaction.record(memberId, groupId, Money.of(BigDecimal.valueOf(1000)), TransactionType.CONTRIBUTION);
        txn.settle();

        IllegalStateException exception = assertThrows(IllegalStateException.class, txn::settle);
        assertTrue(exception.getMessage().contains("SETTLED"));
    }

    @Test
    public void testSettleFromReversedThrowsException() {
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Transaction txn = Transaction.record(memberId, groupId, Money.of(BigDecimal.valueOf(1000)), TransactionType.CONTRIBUTION);
        txn.reverse("invalid");

        IllegalStateException exception = assertThrows(IllegalStateException.class, txn::settle);
        assertTrue(exception.getMessage().contains("REVERSED"));
    }

    @Test
    public void testReverseTransitionsToReversed() {
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Transaction txn = Transaction.record(memberId, groupId, Money.of(BigDecimal.valueOf(1000)), TransactionType.CONTRIBUTION);

        txn.reverse("manual correction");

        assertEquals(TransactionStatus.REVERSED, txn.getStatus());
        assertEquals(2, txn.getDomainEvents().size());
        assertEquals("TransactionRecorded", txn.getDomainEvents().get(0).getEventType());
        assertEquals("TransactionReversed", txn.getDomainEvents().get(1).getEventType());

        TransactionReversed event = (TransactionReversed) txn.getDomainEvents().get(1);
        assertEquals("manual correction", event.getReason());
    }

    @Test
    public void testReverseWithEmptyReasonThrowsException() {
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Transaction txn = Transaction.record(memberId, groupId, Money.of(BigDecimal.valueOf(1000)), TransactionType.CONTRIBUTION);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> txn.reverse(""));
        assertTrue(exception.getMessage().contains("reason"));
    }

    @Test
    public void testReverseFromReversedThrowsException() {
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Transaction txn = Transaction.record(memberId, groupId, Money.of(BigDecimal.valueOf(1000)), TransactionType.CONTRIBUTION);
        txn.reverse("first reversal");

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> txn.reverse("second reversal"));
        assertTrue(exception.getMessage().contains("already reversed"));
    }
}
