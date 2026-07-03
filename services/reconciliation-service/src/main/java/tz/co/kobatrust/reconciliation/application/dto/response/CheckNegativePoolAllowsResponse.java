package tz.co.kobatrust.reconciliation.application.dto.response;

/** Response indicating if negative pool allows disbursement. */
public record CheckNegativePoolAllowsResponse(
    boolean isAllowed,
    String reason
) { }
