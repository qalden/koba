package tz.co.kobatrust.reconciliation.application.dto.request;

import java.util.UUID;

public record ResolveVarianceRequest(UUID groupId, String resolutionNotes) {}
