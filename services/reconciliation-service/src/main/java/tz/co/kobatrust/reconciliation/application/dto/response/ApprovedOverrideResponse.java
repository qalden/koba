package tz.co.kobatrust.reconciliation.application.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Response containing approved override details.
 *
 * @param id the override identifier
 * @param groupId the group identifier
 * @param memberId the member identifier
 * @param disbursementAmount the disbursement amount approved
 * @param approvedAt the timestamp when approved
 * @param expiresAt the timestamp when override expires
 * @param status the override status
 * @param isActive true if override is currently active
 */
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
