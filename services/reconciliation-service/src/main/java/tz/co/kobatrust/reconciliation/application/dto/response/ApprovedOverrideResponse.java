package tz.co.kobatrust.reconciliation.application.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record ApprovedOverrideResponse(
    UUID id,
    UUID groupId,
    UUID memberId,
    BigDecimal disbursementAmount,
    String status,
    LocalDateTime expiresAt,
    LocalDateTime approvedAt
)  { }
