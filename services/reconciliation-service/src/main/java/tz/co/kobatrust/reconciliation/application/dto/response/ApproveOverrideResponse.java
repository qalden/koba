package tz.co.kobatrust.reconciliation.application.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record ApproveOverrideResponse(
    UUID overrideId,
    String status,
    LocalDateTime expiresAt
)  { }
