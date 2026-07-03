package tz.co.kobatrust.reconciliation.application.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/** Response containing approved override details. */
public record ApprovedOverrideResponse(
    UUID id,
    UUID groupId,
    UUID memberId,
    BigDecimal disbursementAmount,
    LocalDateTime approvedAt,
    LocalDateTime expiresAt,
    String status,
    boolean isActive
) { }
