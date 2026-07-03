package tz.co.kobatrust.reconciliation.application.dto.response;

import java.util.UUID;

/**
 * Response from resolving variance.
 *
 * @param groupId the group identifier
 */
public record ResolveVarianceResponse(UUID groupId) { }
