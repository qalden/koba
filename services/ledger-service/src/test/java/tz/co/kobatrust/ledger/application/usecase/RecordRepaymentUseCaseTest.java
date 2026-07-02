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
import tz.co.kobatrust.ledger.api.dto.request.RecordRepaymentRequest;
import tz.co.kobatrust.ledger.api.dto.response.TransactionResponse;
import tz.co.kobatrust.ledger.domain.aggregate.Transaction;
import tz.co.kobatrust.ledger.domain.repository.TransactionRepository;
import tz.co.kobatrust.ledger.domain.value.Money;
import tz.co.kobatrust.ledger.domain.value.TransactionType;

@ExtendWith(MockitoExtension.class)
public class RecordRepaymentUseCaseTest {

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private RecordRepaymentUseCase recordRepaymentUseCase;

    @Test
    public void recordRepaymentPersistsAndReturnsResponse() {
        UUID loanId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        BigDecimal amount = BigDecimal.valueOf(100_000);

        RecordRepaymentRequest request = new RecordRepaymentRequest(
            loanId,
            memberId,
            groupId,
            amount
        );

        Transaction savedTransaction = Transaction.record(
            memberId,
            groupId,
            Money.of(amount),
            TransactionType.LOAN_REPAYMENT
        );

        when(transactionRepository.save(any(Transaction.class))).thenReturn(Mono.empty());
        when(transactionRepository.findById(any(UUID.class)))
            .thenReturn(Mono.just(java.util.Optional.of(savedTransaction)));

        StepVerifier.create(recordRepaymentUseCase.execute(request))
            .assertNext(response -> {
                assertEquals(TransactionType.LOAN_REPAYMENT, response.type());
                assertEquals(0, amount.compareTo(response.amount()));
                assertEquals(memberId, response.memberId());
                assertEquals(groupId, response.groupId());
            })
            .verifyComplete();

        verify(transactionRepository).save(any(Transaction.class));
    }
}
