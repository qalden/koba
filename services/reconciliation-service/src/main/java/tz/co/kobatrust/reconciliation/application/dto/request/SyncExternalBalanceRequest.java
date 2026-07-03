package tz.co.kobatrust.reconciliation.application.dto.request;

import java.math.BigDecimal;
import java.util.UUID;

/** Request to sync external balance from M-Koba. */
public record SyncExternalBalanceRequest(UUID groupId, BigDecimal externalBalance) { }
