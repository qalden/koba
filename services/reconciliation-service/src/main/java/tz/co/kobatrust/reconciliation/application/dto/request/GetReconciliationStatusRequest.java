package tz.co.kobatrust.reconciliation.application.dto.request;

import java.util.UUID;

/**
 * Request to get reconciliation status.
 *
 * @param groupId the group identifier
 */
public record GetReconciliationStatusRequest(UUID groupId) { }
