package tz.co.kobatrust.ledger.application.usecase;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import tz.co.kobatrust.ledger.api.dto.request.ListTransactionsRequest;
import tz.co.kobatrust.ledger.api.dto.response.TransactionResponse;
import tz.co.kobatrust.ledger.domain.aggregate.Transaction;
import tz.co.kobatrust.ledger.domain.repository.TransactionRepository;

@Component
public class ListTransactionsUseCase {

    private final TransactionRepository transactionRepository;

    public ListTransactionsUseCase(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public Flux<TransactionResponse> execute(ListTransactionsRequest request) {
        return transactionRepository.findByGroupId(request.groupId())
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
