package tz.co.kobatrust.ledger.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.ledger.domain.aggregate.Transaction;
import tz.co.kobatrust.ledger.domain.value.Money;
import tz.co.kobatrust.ledger.domain.value.TransactionStatus;
import tz.co.kobatrust.ledger.domain.value.TransactionType;

public class TransactionTest {

    @Test
    public void recordTransactionCreatesWithCompletedStatus() {
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Money amount = Money.of(BigDecimal.valueOf(50_000));

        Transaction txn = Transaction.record(memberId, groupId, amount, TransactionType.CONTRIBUTION);

        assertEquals(memberId, txn.getMemberId());
        assertEquals(groupId, txn.getGroupId());
        assertEquals(amount, txn.getAmount());
        assertEquals(TransactionType.CONTRIBUTION, txn.getType());
        assertEquals(TransactionStatus.COMPLETED, txn.getStatus());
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
}
