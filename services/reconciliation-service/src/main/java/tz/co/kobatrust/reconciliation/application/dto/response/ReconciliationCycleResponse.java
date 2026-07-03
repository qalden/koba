package tz.co.kobatrust.reconciliation.application.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/** Response containing reconciliation cycle details. */
public record ReconciliationCycleResponse(
    UUID id,
    UUID groupId,
    BigDecimal bookBalance,
    BigDecimal externalBalance,
    BigDecimal variance,
    String status,
    LocalDateTime syncedAt,
    LocalDateTime resolvedAt,
    String resolutionNotes
) { }
