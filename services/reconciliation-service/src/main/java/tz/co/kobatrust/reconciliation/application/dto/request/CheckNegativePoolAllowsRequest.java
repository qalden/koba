package tz.co.kobatrust.reconciliation.application.dto.request;

import java.math.BigDecimal;
import java.util.UUID;

public record CheckNegativePoolAllowsRequest(
    UUID groupId,
    UUID memberId,
    BigDecimal proposedDisbursement,
    BigDecimal currentPoolBalance
) {}
