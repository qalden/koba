package tz.co.kobatrust.ledger.api.dto.request;

import java.math.BigDecimal;
import java.util.UUID;

public record RecordRepaymentRequest(
    UUID loanId,
    UUID memberId,
    UUID groupId,
    BigDecimal amount
) {}
