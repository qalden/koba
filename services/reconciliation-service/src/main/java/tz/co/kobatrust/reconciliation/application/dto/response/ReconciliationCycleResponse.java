package tz.co.kobatrust.reconciliation.application.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Response containing reconciliation cycle details.
 *
 * @param id the cycle identifier
 * @param groupId the group identifier
 * @param bookBalance the book balance (ledger system of record)
 * @param externalBalance the external balance (M-Koba)
 * @param variance the variance between book and external balance
 * @param status the reconciliation cycle status
 * @param syncedAt the timestamp when last synced
 * @param resolvedAt the timestamp when variance resolved
 * @param resolutionNotes notes on variance resolution
 */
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
