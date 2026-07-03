package tz.co.kobatrust.reconciliation.application.dto.request;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/** Request to approve loan disbursement with negative pool override. */
public record ApproveLoanDisbursementWithNegativePoolOverrideRequest(
    UUID groupId,
    UUID memberId,
    BigDecimal disbursementAmount,
    LocalDateTime expiresAt,
    String approvedBy,
    String reason
) { }
