package tz.co.kobatrust.reconciliation.application.dto.request;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Request to check if negative pool allows disbursement.
 *
 * @param groupId the group identifier
 * @param memberId the member identifier
 * @param proposedDisbursement the proposed disbursement amount
 * @param currentPoolBalance the current pool balance
 */
public record CheckNegativePoolAllowsRequest(
    UUID groupId,
    UUID memberId,
    BigDecimal proposedDisbursement,
    BigDecimal currentPoolBalance
) { }
