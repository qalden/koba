package tz.co.kobatrust.reconciliation.application.dto.request;

import java.util.UUID;

/** Request to resolve variance. */
public record ResolveVarianceRequest(UUID groupId, String resolutionNotes) { }
