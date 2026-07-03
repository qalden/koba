package tz.co.kobatrust.reconciliation.application.dto.response;

import java.time.LocalDateTime;

public record CheckVarianceBlocksResponse(
    boolean allowed,
    LocalDateTime checkedAt
)  { }
