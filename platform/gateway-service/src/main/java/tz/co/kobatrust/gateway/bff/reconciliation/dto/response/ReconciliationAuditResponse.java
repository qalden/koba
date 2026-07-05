package tz.co.kobatrust.gateway.bff.reconciliation.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Audit trail for reconciliation cycle.
 * Records all actions taken during reconciliation workflow.
 */
public record ReconciliationAuditResponse(
    @JsonProperty("reconciliationId")
    UUID reconciliationId,

    @JsonProperty("entries")
    List<AuditEntry> entries
) {
    public record AuditEntry(
        @JsonProperty("timestamp")
        LocalDateTime timestamp,

        @JsonProperty("action")
        String action,

        @JsonProperty("actor")
        String actor,

        @JsonProperty("details")
        String details
    ) {}
}
