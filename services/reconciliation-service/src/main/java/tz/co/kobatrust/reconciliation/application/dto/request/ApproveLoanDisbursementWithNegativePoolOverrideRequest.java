package tz.co.kobatrust.reconciliation.application.dto.request;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record ApproveLoanDisbursementWithNegativePoolOverrideRequest(
    UUID groupId,
    UUID memberId,
    BigDecimal disbursementAmount,
    LocalDateTime expiresAt,
    String approvedBy,
    String reason
) {}
