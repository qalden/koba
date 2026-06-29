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
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tz.co.kobatrust.ledger.api.dto.request.RecordTransactionRequest;
import tz.co.kobatrust.ledger.api.dto.response.TransactionResponse;
import tz.co.kobatrust.ledger.domain.aggregate.Transaction;
import tz.co.kobatrust.ledger.domain.repository.TransactionRepository;
import tz.co.kobatrust.ledger.domain.value.Money;
import tz.co.kobatrust.ledger.domain.value.TransactionType;

@ExtendWith(MockitoExtension.class)
public class RecordTransactionUseCaseTest {

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private RecordTransactionUseCase recordTransactionUseCase;

    @Test
    public void recordTransactionPersistsAndReturnsResponse() {
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        RecordTransactionRequest request = new RecordTransactionRequest(
            memberId,
            groupId,
            BigDecimal.valueOf(50_000),
            TransactionType.CONTRIBUTION
        );

        Transaction savedTransaction = Transaction.record(
            memberId,
            groupId,
            Money.of(BigDecimal.valueOf(50_000)),
            TransactionType.CONTRIBUTION
        );

        when(transactionRepository.save(any(Transaction.class))).thenReturn(Mono.empty());
        when(transactionRepository.findById(any(UUID.class)))
            .thenReturn(Mono.just(java.util.Optional.of(savedTransaction)));

        StepVerifier.create(recordTransactionUseCase.execute(request))
            .assertNext(response -> {
                assertEquals(TransactionType.CONTRIBUTION, response.type());
                assertEquals(0, BigDecimal.valueOf(50_000).compareTo(response.amount()));
            })
            .verifyComplete();

        verify(transactionRepository).save(any(Transaction.class));
    }
}
