package tz.co.kobatrust.reconciliation.application.dto.response;

/**
 * Response indicating if negative pool allows disbursement.
 *
 * @param isAllowed true if disbursement is allowed
 * @param reason the reason why allowed (or why not)
 */
public record CheckNegativePoolAllowsResponse(
    boolean isAllowed,
    String reason
) { }
