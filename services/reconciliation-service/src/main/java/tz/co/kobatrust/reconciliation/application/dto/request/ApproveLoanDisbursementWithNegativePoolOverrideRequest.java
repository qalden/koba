package tz.co.kobatrust.reconciliation.application.dto.request;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Request to approve loan disbursement with negative pool override.
 *
 * @param groupId the group identifier
 * @param memberId the member identifier
 * @param disbursementAmount the disbursement amount to approve
 * @param expiresAt the timestamp when override expires
 * @param approvedBy the user who approved the override
 * @param reason the reason for the override
 */
public record ApproveLoanDisbursementWithNegativePoolOverrideRequest(
    UUID groupId,
    UUID memberId,
    BigDecimal disbursementAmount,
    LocalDateTime expiresAt,
    String approvedBy,
    String reason
) { }
