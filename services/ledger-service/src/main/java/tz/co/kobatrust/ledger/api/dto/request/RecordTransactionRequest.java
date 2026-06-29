package tz.co.kobatrust.ledger.api.dto.request;

import java.math.BigDecimal;
import java.util.UUID;
import tz.co.kobatrust.ledger.domain.value.TransactionType;

public record RecordTransactionRequest(
    UUID memberId,
    UUID groupId,
    BigDecimal amount,
    TransactionType type
) {}
