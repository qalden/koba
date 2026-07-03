package tz.co.kobatrust.reconciliation.application.dto.response;

/** Response indicating if variance blocks operations. */
public record CheckVarianceBlocksResponse(
    boolean isBlocked,
    String reason
) { }
