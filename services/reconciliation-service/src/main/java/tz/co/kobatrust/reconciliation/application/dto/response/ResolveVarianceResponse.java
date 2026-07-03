package tz.co.kobatrust.reconciliation.application.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record ResolveVarianceResponse(
    UUID groupId,
    String status,
    LocalDateTime resolvedAt
)  { }
