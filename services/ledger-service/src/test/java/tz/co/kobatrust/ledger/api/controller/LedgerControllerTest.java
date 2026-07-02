package tz.co.kobatrust.ledger.api.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tz.co.kobatrust.ledger.api.dto.request.GetBalanceRequest;
import tz.co.kobatrust.ledger.api.dto.request.ListTransactionsRequest;
import tz.co.kobatrust.ledger.api.dto.request.RecordRepaymentRequest;
import tz.co.kobatrust.ledger.api.dto.request.RecordTransactionRequest;
import tz.co.kobatrust.ledger.api.dto.response.BalanceResponse;
import tz.co.kobatrust.ledger.api.dto.response.TransactionResponse;
import tz.co.kobatrust.ledger.application.usecase.GetBalanceUseCase;
import tz.co.kobatrust.ledger.application.usecase.ListTransactionsUseCase;
import tz.co.kobatrust.ledger.application.usecase.RecordRepaymentUseCase;
import tz.co.kobatrust.ledger.application.usecase.RecordTransactionUseCase;
import tz.co.kobatrust.ledger.domain.value.TransactionStatus;
import tz.co.kobatrust.ledger.domain.value.TransactionType;

@ExtendWith(MockitoExtension.class)
public class LedgerControllerTest {

    @Mock
    private RecordTransactionUseCase recordTransactionUseCase;

    @Mock
    private GetBalanceUseCase getBalanceUseCase;

    @Mock
    private ListTransactionsUseCase listTransactionsUseCase;

    @Mock
    private RecordRepaymentUseCase recordRepaymentUseCase;

    @InjectMocks
    private LedgerController ledgerController;

    private UUID memberId;
    private UUID groupId;
    private UUID transactionId;

    @BeforeEach
    public void setUp() {
        memberId = UUID.randomUUID();
        groupId = UUID.randomUUID();
        transactionId = UUID.randomUUID();
    }

    @Test
    public void recordTransactionReturns201() {
        RecordTransactionRequest request = new RecordTransactionRequest(
            memberId,
            groupId,
            BigDecimal.valueOf(50_000),
            TransactionType.CONTRIBUTION
        );

        TransactionResponse response = new TransactionResponse(
            transactionId,
            memberId,
            groupId,
            BigDecimal.valueOf(50_000),
            TransactionType.CONTRIBUTION,
            TransactionStatus.RECORDED,
            LocalDate.now()
        );

        when(recordTransactionUseCase.execute(any(RecordTransactionRequest.class)))
            .thenReturn(Mono.just(response));

        StepVerifier.create(ledgerController.recordTransaction(request))
            .assertNext(responseEntity -> {
                assertEquals(201, responseEntity.getStatusCode().value());
                assertEquals(response, responseEntity.getBody());
            })
            .verifyComplete();

        verify(recordTransactionUseCase).execute(any(RecordTransactionRequest.class));
    }

    @Test
    public void listTransactionsReturns200() {
        TransactionResponse tx1 = new TransactionResponse(
            UUID.randomUUID(),
            memberId,
            groupId,
            BigDecimal.valueOf(50_000),
            TransactionType.CONTRIBUTION,
            TransactionStatus.RECORDED,
            LocalDate.now()
        );

        TransactionResponse tx2 = new TransactionResponse(
            UUID.randomUUID(),
            memberId,
            groupId,
            BigDecimal.valueOf(30_000),
            TransactionType.LOAN_REPAYMENT,
            TransactionStatus.RECORDED,
            LocalDate.now()
        );

        when(listTransactionsUseCase.execute(any(ListTransactionsRequest.class)))
            .thenReturn(Flux.just(tx1, tx2));

        StepVerifier.create(ledgerController.listTransactions(groupId).collectList())
            .assertNext(responses -> {
                assertEquals(2, responses.size());
                assertEquals(tx1, responses.get(0));
                assertEquals(tx2, responses.get(1));
            })
            .verifyComplete();

        verify(listTransactionsUseCase).execute(any(ListTransactionsRequest.class));
    }

    @Test
    public void getBalanceReturns200() {
        BalanceResponse balanceResponse = new BalanceResponse(
            groupId,
            BigDecimal.valueOf(100_000),
            LocalDate.now()
        );

        when(getBalanceUseCase.execute(any(GetBalanceRequest.class)))
            .thenReturn(Mono.just(balanceResponse));

        StepVerifier.create(ledgerController.getBalance(groupId, LocalDate.now()))
            .assertNext(responseEntity -> {
                assertEquals(200, responseEntity.getStatusCode().value());
                assertEquals(balanceResponse, responseEntity.getBody());
            })
            .verifyComplete();

        verify(getBalanceUseCase).execute(any(GetBalanceRequest.class));
    }

    @Test
    public void recordRepaymentReturns201() {
        UUID loanId = UUID.randomUUID();

        RecordRepaymentRequest request = new RecordRepaymentRequest(
            loanId,
            memberId,
            groupId,
            BigDecimal.valueOf(50_000)
        );

        TransactionResponse response = new TransactionResponse(
            transactionId,
            memberId,
            groupId,
            BigDecimal.valueOf(50_000),
            TransactionType.LOAN_REPAYMENT,
            TransactionStatus.RECORDED,
            LocalDate.now()
        );

        when(recordRepaymentUseCase.execute(any(RecordRepaymentRequest.class)))
            .thenReturn(Mono.just(response));

        StepVerifier.create(ledgerController.recordRepayment(request))
            .assertNext(responseEntity -> {
                assertEquals(201, responseEntity.getStatusCode().value());
                assertEquals(response, responseEntity.getBody());
            })
            .verifyComplete();

        verify(recordRepaymentUseCase).execute(any(RecordRepaymentRequest.class));
    }
}
