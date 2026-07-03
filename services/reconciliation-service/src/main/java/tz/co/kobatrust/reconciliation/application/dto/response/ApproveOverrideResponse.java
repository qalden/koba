package tz.co.kobatrust.reconciliation.application.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/** Response from approving override. */
public record ApproveOverrideResponse(
    UUID overrideId,
    UUID groupId,
    UUID memberId,
    BigDecimal disbursementAmount,
    LocalDateTime approvedAt,
    LocalDateTime expiresAt
) { }
