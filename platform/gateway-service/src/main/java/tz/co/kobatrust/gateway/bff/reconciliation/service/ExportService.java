package tz.co.kobatrust.gateway.bff.reconciliation.service;

import java.util.UUID;
import org.springframework.core.io.Resource;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.gateway.bff.reconciliation.dto.request.ExportRequest;

/**
 * Service for exporting reconciliation data in multiple formats.
 *
 * Supports CSV, XLSX (Excel), and PDF formats with configurable
 * options for including unmatched transactions and audit trails.
 */
public interface ExportService {

    /**
     * Export reconciliation data as CSV.
     *
     * @param reconciliationId the reconciliation cycle ID
     * @param includeUnmatched whether to include unmatched transactions
     * @param includeAuditTrail whether to include audit trail entries
     * @return Mono with CSV file resource
     */
    Mono<Resource> exportAsCsv(
        UUID reconciliationId,
        boolean includeUnmatched,
        boolean includeAuditTrail
    );

    /**
     * Export reconciliation data as Excel (XLSX).
     *
     * @param reconciliationId the reconciliation cycle ID
     * @param includeUnmatched whether to include unmatched transactions
     * @param includeAuditTrail whether to include audit trail entries
     * @return Mono with XLSX file resource
     */
    Mono<Resource> exportAsExcel(
        UUID reconciliationId,
        boolean includeUnmatched,
        boolean includeAuditTrail
    );

    /**
     * Export reconciliation data as PDF.
     *
     * @param reconciliationId the reconciliation cycle ID
     * @param includeUnmatched whether to include unmatched transactions
     * @param includeAuditTrail whether to include audit trail entries
     * @return Mono with PDF file resource
     */
    Mono<Resource> exportAsPdf(
        UUID reconciliationId,
        boolean includeUnmatched,
        boolean includeAuditTrail
    );

    /**
     * Export reconciliation data in requested format.
     *
     * @param request the export request
     * @return Mono with file resource
     */
    Mono<Resource> export(ExportRequest request);
}
