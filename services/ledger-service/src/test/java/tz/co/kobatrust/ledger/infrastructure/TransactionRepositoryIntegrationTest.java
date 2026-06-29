package tz.co.kobatrust.ledger.infrastructure;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.r2dbc.DataR2dbcTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import reactor.test.StepVerifier;
import tz.co.kobatrust.ledger.domain.aggregate.Transaction;
import tz.co.kobatrust.ledger.domain.repository.TransactionRepository;
import tz.co.kobatrust.ledger.domain.value.Money;
import tz.co.kobatrust.ledger.domain.value.TransactionType;
import tz.co.kobatrust.ledger.infrastructure.messaging.NoOpEventPublisher;
import tz.co.kobatrust.ledger.infrastructure.persistence.TransactionRepositoryImpl;

@Testcontainers
@DataR2dbcTest
@Import({TransactionRepositoryImpl.class, NoOpEventPublisher.class})
public class TransactionRepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15");

    @Autowired
    private TransactionRepositoryImpl transactionRepository;

    @Test
    public void saveTransactionPersistsSuccessfully() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        Transaction transaction = Transaction.record(
            memberId,
            groupId,
            Money.of(BigDecimal.valueOf(50_000)),
            TransactionType.CONTRIBUTION
        );

        StepVerifier.create(transactionRepository.save(transaction))
            .expectComplete()
            .verify();
    }

    @Test
    public void findByIdRetrievesSavedTransaction() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        Transaction transaction = Transaction.record(
            memberId,
            groupId,
            Money.of(BigDecimal.valueOf(100_000)),
            TransactionType.LOAN_DISBURSEMENT
        );
        UUID txnId = transaction.getId();

        StepVerifier.create(transactionRepository.save(transaction)
            .then(transactionRepository.findById(txnId)))
            .assertNext(retrieved -> {
                assertTrue(retrieved.isPresent());
                assertEquals(memberId, retrieved.get().getMemberId());
                assertEquals(TransactionType.LOAN_DISBURSEMENT, retrieved.get().getType());
            })
            .verifyComplete();
    }

    @Test
    public void findByGroupIdReturnsAllGroupTransactions() {
        UUID groupId = UUID.randomUUID();
        UUID member1 = UUID.randomUUID();
        UUID member2 = UUID.randomUUID();

        Transaction txn1 = Transaction.record(member1, groupId, Money.of(BigDecimal.valueOf(50_000)), TransactionType.CONTRIBUTION);
        Transaction txn2 = Transaction.record(member2, groupId, Money.of(BigDecimal.valueOf(30_000)), TransactionType.CONTRIBUTION);

        StepVerifier.create(transactionRepository.save(txn1)
            .then(transactionRepository.save(txn2))
            .then(transactionRepository.findByGroupId(groupId).collectList()))
            .assertNext(transactions -> {
                assertEquals(2, transactions.size());
            })
            .verifyComplete();
    }

    @Test
    public void findByMemberIdReturnsMemberTransactions() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        Transaction txn = Transaction.record(memberId, groupId, Money.of(BigDecimal.valueOf(75_000)), TransactionType.LOAN_REPAYMENT);

        StepVerifier.create(transactionRepository.save(txn)
            .then(transactionRepository.findByMemberId(memberId).collectList()))
            .assertNext(transactions -> {
                assertEquals(1, transactions.size());
                assertEquals(memberId, transactions.get(0).getMemberId());
            })
            .verifyComplete();
    }

    @Test
    public void findByGroupIdAndMemberIdFiltersCorrectly() {
        UUID groupId = UUID.randomUUID();
        UUID member1 = UUID.randomUUID();
        UUID member2 = UUID.randomUUID();

        Transaction txn1 = Transaction.record(member1, groupId, Money.of(BigDecimal.valueOf(50_000)), TransactionType.CONTRIBUTION);
        Transaction txn2 = Transaction.record(member2, groupId, Money.of(BigDecimal.valueOf(30_000)), TransactionType.CONTRIBUTION);

        StepVerifier.create(transactionRepository.save(txn1)
            .then(transactionRepository.save(txn2))
            .then(transactionRepository.findByGroupIdAndMemberId(groupId, member1).collectList()))
            .assertNext(transactions -> {
                assertEquals(1, transactions.size());
                assertEquals(member1, transactions.get(0).getMemberId());
            })
            .verifyComplete();
    }
}
