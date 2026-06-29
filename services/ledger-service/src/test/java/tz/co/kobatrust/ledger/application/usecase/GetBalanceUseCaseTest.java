package tz.co.kobatrust.ledger.application.usecase;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;
import tz.co.kobatrust.ledger.api.dto.request.GetBalanceRequest;
import tz.co.kobatrust.ledger.domain.aggregate.Transaction;
import tz.co.kobatrust.ledger.domain.repository.TransactionRepository;
import tz.co.kobatrust.ledger.domain.service.BalanceComputationService;
import tz.co.kobatrust.ledger.domain.value.Money;
import tz.co.kobatrust.ledger.domain.value.RunningBalance;
import tz.co.kobatrust.ledger.domain.value.TransactionType;

@ExtendWith(MockitoExtension.class)
public class GetBalanceUseCaseTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private BalanceComputationService balanceComputationService;

    @InjectMocks
    private GetBalanceUseCase getBalanceUseCase;

    @Test
    public void getBalanceComputesFromTransactions() {
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        LocalDate asOf = LocalDate.now();

        Transaction txn = Transaction.record(
            memberId,
            groupId,
            Money.of(BigDecimal.valueOf(100_000)),
            TransactionType.CONTRIBUTION
        );

        when(transactionRepository.findByGroupId(groupId)).thenReturn(Flux.just(txn));
        when(balanceComputationService.computeBalance(any(), any()))
            .thenReturn(new RunningBalance(
                Money.of(BigDecimal.valueOf(100_000)),
                asOf
            ));

        StepVerifier.create(getBalanceUseCase.execute(new GetBalanceRequest(groupId, asOf)))
            .assertNext(response -> {
                assertEquals(groupId, response.groupId());
                assertEquals(0, BigDecimal.valueOf(100_000).compareTo(response.balance()));
            })
            .verifyComplete();
    }
}
