package tz.co.kobatrust.ledger.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.ledger.domain.aggregate.Transaction;
import tz.co.kobatrust.ledger.domain.service.BalanceComputationService;
import tz.co.kobatrust.ledger.domain.value.Money;
import tz.co.kobatrust.ledger.domain.value.RunningBalance;
import tz.co.kobatrust.ledger.domain.value.TransactionType;

public class BalanceComputationServiceTest {

    private final BalanceComputationService service = new BalanceComputationService();

    @Test
    public void computeBalanceSumsAllRecordedTransactions() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        Transaction txn1 = Transaction.record(memberId, groupId, Money.of(BigDecimal.valueOf(50_000)), TransactionType.CONTRIBUTION);
        Transaction txn2 = Transaction.record(memberId, groupId, Money.of(BigDecimal.valueOf(30_000)), TransactionType.INTEREST_ACCRUAL);

        List<Transaction> transactions = new ArrayList<>();
        transactions.add(txn1);
        transactions.add(txn2);

        RunningBalance balance = service.computeCurrentBalance(transactions);

        assertEquals(0, BigDecimal.valueOf(80_000).compareTo(balance.getBalance().getAmount()));
    }

    @Test
    public void computeBalanceRespectsAsOfDate() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        Transaction txn1 = Transaction.record(memberId, groupId, Money.of(BigDecimal.valueOf(50_000)), TransactionType.CONTRIBUTION);

        List<Transaction> transactions = new ArrayList<>();
        transactions.add(txn1);

        LocalDate pastDate = txn1.getRecordedDate().minusDays(1);
        RunningBalance balance = service.computeBalance(transactions, pastDate);

        assertTrue(balance.getBalance().isZero());
    }

    @Test
    public void computeBalanceForMultipleMembers() {
        UUID groupId = UUID.randomUUID();
        UUID member1 = UUID.randomUUID();
        UUID member2 = UUID.randomUUID();

        Transaction txn1 = Transaction.record(member1, groupId, Money.of(BigDecimal.valueOf(100_000)), TransactionType.CONTRIBUTION);
        Transaction txn2 = Transaction.record(member2, groupId, Money.of(BigDecimal.valueOf(50_000)), TransactionType.CONTRIBUTION);

        List<Transaction> transactions = new ArrayList<>();
        transactions.add(txn1);
        transactions.add(txn2);

        RunningBalance balance = service.computeCurrentBalance(transactions);

        assertEquals(0, BigDecimal.valueOf(150_000).compareTo(balance.getBalance().getAmount()));
    }

    @Test
    public void computeBalanceByMemberFiltersCorrectly() {
        UUID groupId = UUID.randomUUID();
        UUID member1 = UUID.randomUUID();
        UUID member2 = UUID.randomUUID();

        Transaction txn1 = Transaction.record(member1, groupId, Money.of(BigDecimal.valueOf(100_000)), TransactionType.CONTRIBUTION);
        Transaction txn2 = Transaction.record(member2, groupId, Money.of(BigDecimal.valueOf(50_000)), TransactionType.CONTRIBUTION);

        List<Transaction> transactions = new ArrayList<>();
        transactions.add(txn1);
        transactions.add(txn2);

        RunningBalance member1Balance = service.computeBalanceByMember(transactions, member1, LocalDate.now());

        assertEquals(0, BigDecimal.valueOf(100_000).compareTo(member1Balance.getBalance().getAmount()));
    }

    @Test
    public void testReversedTransactionsExcludedFromBalance() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        Transaction txn1 = Transaction.record(memberId, groupId, Money.of(BigDecimal.valueOf(1000)), TransactionType.CONTRIBUTION);
        Transaction txn2 = Transaction.record(memberId, groupId, Money.of(BigDecimal.valueOf(500)), TransactionType.CONTRIBUTION);

        // Reverse the second transaction
        txn2.reverse("data correction");

        List<Transaction> transactions = new ArrayList<>();
        transactions.add(txn1);
        transactions.add(txn2);

        RunningBalance balance = service.computeCurrentBalance(transactions);

        // Only the first transaction should count; the reversed one should be excluded
        assertEquals(0, BigDecimal.valueOf(1000).compareTo(balance.getBalance().getAmount()));
    }
}
