package tz.co.kobatrust.ledger.application.usecase;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;
import tz.co.kobatrust.ledger.api.dto.request.ListTransactionsRequest;
import tz.co.kobatrust.ledger.domain.aggregate.Transaction;
import tz.co.kobatrust.ledger.domain.repository.TransactionRepository;
import tz.co.kobatrust.ledger.domain.value.Money;
import tz.co.kobatrust.ledger.domain.value.TransactionType;

@ExtendWith(MockitoExtension.class)
public class ListTransactionsUseCaseTest {

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private ListTransactionsUseCase listTransactionsUseCase;

    @Test
    public void listTransactionsReturnsAllGroupTransactions() {
        UUID groupId = UUID.randomUUID();
        UUID member1 = UUID.randomUUID();
        UUID member2 = UUID.randomUUID();

        Transaction txn1 = Transaction.record(member1, groupId, Money.of(BigDecimal.valueOf(50_000)), TransactionType.CONTRIBUTION);
        Transaction txn2 = Transaction.record(member2, groupId, Money.of(BigDecimal.valueOf(30_000)), TransactionType.INTEREST_ACCRUAL);

        when(transactionRepository.findByGroupId(groupId)).thenReturn(Flux.just(txn1, txn2));

        StepVerifier.create(listTransactionsUseCase.execute(new ListTransactionsRequest(groupId)).collectList())
            .assertNext(responses -> {
                assertEquals(2, responses.size());
                assertEquals(TransactionType.CONTRIBUTION, responses.get(0).type());
                assertEquals(TransactionType.INTEREST_ACCRUAL, responses.get(1).type());
            })
            .verifyComplete();
    }
}
