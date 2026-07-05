package tz.co.kobatrust.gateway.bff.reconciliation.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response containing exported reconciliation data.
 *
 * For file downloads, the actual file content is sent as response body
 * with appropriate Content-Type and Content-Disposition headers.
 */
public record ExportResponse(
    @JsonProperty("fileName")
    String fileName,

    @JsonProperty("format")
    String format,

    @JsonProperty("size")
    Long size,

    @JsonProperty("rowsExported")
    Integer rowsExported
) {}
