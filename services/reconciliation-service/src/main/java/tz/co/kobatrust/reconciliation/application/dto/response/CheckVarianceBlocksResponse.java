package tz.co.kobatrust.reconciliation.application.dto.response;

/**
 * Response indicating if variance blocks operations.
 *
 * @param isBlocked true if variance blocks operations
 * @param reason the reason why variance blocks (or why not)
 */
public record CheckVarianceBlocksResponse(
    boolean isBlocked,
    String reason
) { }
