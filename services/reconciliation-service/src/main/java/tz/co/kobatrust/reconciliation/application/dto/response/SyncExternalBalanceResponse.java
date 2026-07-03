package tz.co.kobatrust.reconciliation.application.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

/** Response from syncing external balance. */
public record SyncExternalBalanceResponse(
    UUID groupId,
    BigDecimal variance,
    String status
) { }
