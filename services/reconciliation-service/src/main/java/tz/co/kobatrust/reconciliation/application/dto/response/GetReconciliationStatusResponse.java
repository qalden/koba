package tz.co.kobatrust.reconciliation.application.dto.response;

import java.util.List;

/** Response containing current reconciliation status. */
public record GetReconciliationStatusResponse(
    ReconciliationCycleResponse latestCycle,
    List<ApprovedOverrideResponse> activeOverrides,
    boolean isOperationBlocked
) { }
