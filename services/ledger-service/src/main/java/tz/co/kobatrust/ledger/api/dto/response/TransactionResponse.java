package tz.co.kobatrust.ledger.api.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import tz.co.kobatrust.ledger.domain.value.TransactionStatus;
import tz.co.kobatrust.ledger.domain.value.TransactionType;

public record TransactionResponse(
    UUID id,
    UUID memberId,
    UUID groupId,
    BigDecimal amount,
    TransactionType type,
    TransactionStatus status,
    LocalDate recordedDate
) {}
