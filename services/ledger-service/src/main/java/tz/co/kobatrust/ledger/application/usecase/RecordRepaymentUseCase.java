package tz.co.kobatrust.ledger.application.usecase;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.ledger.api.dto.request.RecordRepaymentRequest;
import tz.co.kobatrust.ledger.api.dto.response.TransactionResponse;
import tz.co.kobatrust.ledger.application.mapper.TransactionResponseMapper;
import tz.co.kobatrust.ledger.domain.aggregate.Transaction;
import tz.co.kobatrust.ledger.domain.repository.TransactionRepository;
import tz.co.kobatrust.ledger.domain.value.Money;
import tz.co.kobatrust.ledger.domain.value.TransactionType;

@Component
public class RecordRepaymentUseCase {

    private final TransactionRepository transactionRepository;

    public RecordRepaymentUseCase(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public Mono<TransactionResponse> execute(RecordRepaymentRequest request) {
        Transaction transaction = Transaction.record(
            request.memberId(),
            request.groupId(),
            Money.of(request.amount()),
            TransactionType.LOAN_REPAYMENT
        );
        return transactionRepository.save(transaction)
            .map(TransactionResponseMapper::toResponse);
    }
}
