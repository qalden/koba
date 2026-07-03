package tz.co.kobatrust.reconciliation.application.dto.request;

import java.math.BigDecimal;
import java.util.UUID;

/** Request to check if negative pool allows disbursement. */
public record CheckNegativePoolAllowsRequest(
    UUID groupId,
    UUID memberId,
    BigDecimal proposedDisbursement,
    BigDecimal currentPoolBalance
) { }
