package tz.co.kobatrust.gateway.bff.reconciliation.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;

/**
 * Reconciliation status response with matched/unmatched transactions.
 * Provides real-time progress during Excel matching workflow.
 */
public record ReconciliationStatusResponse(
    @JsonProperty("status")
    String status,

    @JsonProperty("progress")
    Integer progress,

    @JsonProperty("matchedCount")
    Integer matchedCount,

    @JsonProperty("unmatchedExcel")
    List<UnmatchedTransaction> unmatchedExcel,

    @JsonProperty("unmatchedSystem")
    List<UnmatchedTransaction> unmatchedSystem,

    @JsonProperty("variance")
    BigDecimal variance,

    @JsonProperty("interestDiscrepancy")
    BigDecimal interestDiscrepancy
) {
    public record UnmatchedTransaction(
        String rowId,
        String member,
        BigDecimal amount,
        String type,
        String date
    ) {}
}
