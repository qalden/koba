package tz.co.kobatrust.reconciliation.application.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Response from approving override.
 *
 * @param overrideId the override identifier
 * @param groupId the group identifier
 * @param memberId the member identifier
 * @param disbursementAmount the disbursement amount approved
 * @param approvedAt the timestamp when approved
 * @param expiresAt the timestamp when override expires
 */
public record ApproveOverrideResponse(
    UUID overrideId,
    UUID groupId,
    UUID memberId,
    BigDecimal disbursementAmount,
    LocalDateTime approvedAt,
    LocalDateTime expiresAt
) { }
