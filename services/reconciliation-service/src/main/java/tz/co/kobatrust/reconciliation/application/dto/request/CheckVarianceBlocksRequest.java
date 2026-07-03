package tz.co.kobatrust.reconciliation.application.dto.request;

import java.util.UUID;

/**
 * Request to check if variance blocks operations.
 *
 * @param groupId the group identifier
 */
public record CheckVarianceBlocksRequest(UUID groupId) { }
