package tz.co.kobatrust.reconciliation.application.dto.response;

import java.util.UUID;

public record CheckNegativePoolAllowsResponse(
    boolean allowed,
    boolean overrideUsed,
    UUID overrideId
)  { }
