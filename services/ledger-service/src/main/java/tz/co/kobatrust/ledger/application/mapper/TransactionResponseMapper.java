package tz.co.kobatrust.ledger.application.mapper;

import tz.co.kobatrust.ledger.api.dto.response.TransactionResponse;
import tz.co.kobatrust.ledger.domain.aggregate.Transaction;

public class TransactionResponseMapper {

    private TransactionResponseMapper() {
        // Utility class
    }

    public static TransactionResponse toResponse(Transaction transaction) {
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
