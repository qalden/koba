package tz.co.kobatrust.reconciliation.application.dto.request;

import java.math.BigDecimal;
import java.util.UUID;

public record SyncExternalBalanceRequest(UUID groupId, BigDecimal externalBalance) {}
