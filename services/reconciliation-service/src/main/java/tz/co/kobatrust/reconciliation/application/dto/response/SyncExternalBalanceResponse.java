package tz.co.kobatrust.reconciliation.application.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Response from syncing external balance.
 *
 * @param groupId the group identifier
 * @param variance the variance between book and external balance
 * @param status the reconciliation cycle status
 */
public record SyncExternalBalanceResponse(
    UUID groupId,
    BigDecimal variance,
    String status
) { }
