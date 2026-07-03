package tz.co.kobatrust.reconciliation.application.dto.request;

import java.util.UUID;

/** Request to check if variance blocks operations. */
public record CheckVarianceBlocksRequest(UUID groupId) { }
