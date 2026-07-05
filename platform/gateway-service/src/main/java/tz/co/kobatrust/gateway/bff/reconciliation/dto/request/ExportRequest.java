package tz.co.kobatrust.gateway.bff.reconciliation.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;

/**
 * Request to export reconciliation data in specified format.
 */
public record ExportRequest(
    @JsonProperty("reconciliationId")
    UUID reconciliationId,

    @JsonProperty("format")
    ExportFormat format,

    @JsonProperty("includeUnmatched")
    boolean includeUnmatched,

    @JsonProperty("includeAuditTrail")
    boolean includeAuditTrail
) {
    public enum ExportFormat {
        CSV("text/csv", ".csv"),
        XLSX("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", ".xlsx"),
        PDF("application/pdf", ".pdf");

        private final String mimeType;
        private final String fileExtension;

        ExportFormat(final String mimeType, final String fileExtension) {
            this.mimeType = mimeType;
            this.fileExtension = fileExtension;
        }

        public String getMimeType() {
            return mimeType;
        }

        public String getFileExtension() {
            return fileExtension;
        }
    }
}
