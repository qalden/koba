package tz.co.kobatrust.reconciliation.application.dto.response;

import java.util.List;
import java.util.UUID;

public record GetReconciliationStatusResponse(
    UUID groupId,
    ReconciliationCycleResponse latestCycle,
    List<ApprovedOverrideResponse> activeOverrides
)  { }
