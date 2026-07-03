package tz.co.kobatrust.reconciliation.application.dto.response;

import java.util.List;

/**
 * Response containing current reconciliation status.
 *
 * @param latestCycle the latest reconciliation cycle
 * @param activeOverrides the list of active overrides
 * @param isOperationBlocked true if operations are blocked by variance
 */
public record GetReconciliationStatusResponse(
    ReconciliationCycleResponse latestCycle,
    List<ApprovedOverrideResponse> activeOverrides,
    boolean isOperationBlocked
) { }
