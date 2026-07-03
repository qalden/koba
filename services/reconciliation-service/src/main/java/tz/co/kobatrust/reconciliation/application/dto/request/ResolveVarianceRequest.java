package tz.co.kobatrust.reconciliation.application.dto.request;

import java.util.UUID;

/**
 * Request to resolve variance.
 *
 * @param groupId the group identifier
 * @param resolutionNotes notes on how variance was resolved
 */
public record ResolveVarianceRequest(UUID groupId, String resolutionNotes) { }
