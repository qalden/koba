package tz.co.kobatrust.reconciliation.application.dto.request;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Request to sync external balance from M-Koba.
 *
 * @param groupId the group identifier
 * @param externalBalance the external balance to sync
 */
public record SyncExternalBalanceRequest(UUID groupId, BigDecimal externalBalance)
    { }
