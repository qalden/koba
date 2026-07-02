package tz.co.kobatrust.ledger.application.usecase;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.ledger.api.dto.request.RecordTransactionRequest;
import tz.co.kobatrust.ledger.api.dto.response.TransactionResponse;
import tz.co.kobatrust.ledger.domain.aggregate.Transaction;
import tz.co.kobatrust.ledger.domain.exception.TransactionNotFoundException;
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
            .then(transactionRepository.findById(transaction.getId()))
            .map(opt -> opt.orElseThrow(() -> new TransactionNotFoundException("Transaction not found")))
            .map(this::toResponse);
    }

    private TransactionResponse toResponse(Transaction transaction) {
        return new TransactionResponse(
            transaction.getId(),
            transaction.getMemberId(),
            transaction.getGroupId(),
            transaction.getAmount().getAmount(),
            transaction.getType(),
            transaction.getStatus(),
            transaction.getRecordedDate()
        );
    }
}
