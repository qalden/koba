package tz.co.kobatrust.ledger.application.usecase;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.ledger.api.dto.request.RecordTransactionRequest;
import tz.co.kobatrust.ledger.api.dto.response.TransactionResponse;
import tz.co.kobatrust.ledger.application.mapper.TransactionResponseMapper;
import tz.co.kobatrust.ledger.domain.aggregate.Transaction;
import tz.co.kobatrust.ledger.domain.repository.TransactionRepository;
import tz.co.kobatrust.ledger.domain.value.Money;

@Component
public class RecordTransactionUseCase {

    private final TransactionRepository transactionRepository;

    public RecordTransactionUseCase(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public Mono<TransactionResponse> execute(RecordTransactionRequest request) {
        Transaction transaction = Transaction.record(
            request.memberId(),
            request.groupId(),
            Money.of(request.amount()),
            request.type()
        );
        return transactionRepository.save(transaction)
            .map(TransactionResponseMapper::toResponse);
    }
}
