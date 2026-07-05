package tz.co.kobatrust.gateway.bff.reconciliation.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;

/**
 * Response after Excel upload and initial parsing.
 * Contains reconciliation ID for status tracking.
 */
public record ReconciliationUploadResponse(
    @JsonProperty("reconciliationId")
    UUID reconciliationId,

    @JsonProperty("status")
    String status,

    @JsonProperty("message")
    String message
) {}
