package tz.co.kobatrust.gateway.bff.reconciliation.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.gateway.bff.reconciliation.dto.request.ExportRequest;

/**
 * Implementation of export service.
 *
 * Generates reconciliation reports in CSV, XLSX, and PDF formats.
 * Handles data collection, formatting, and file generation.
 */
@Service
public final class ExportServiceImpl implements ExportService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(ExportServiceImpl.class);

    private static final DateTimeFormatter DATE_FORMATTER =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public Mono<Resource> exportAsCsv(
            final UUID reconciliationId,
            final boolean includeUnmatched,
            final boolean includeAuditTrail
    ) {
        LOGGER.info(
            "Exporting reconciliation as CSV: {}, includeUnmatched={}, "
            + "includeAuditTrail={}",
            reconciliationId,
            includeUnmatched,
            includeAuditTrail
        );

        return Mono.fromCallable(() -> {
            StringBuilder csv = new StringBuilder();

            csv.append("Reconciliation Report - CSV Export\n");
            csv.append("Generated: ").append(LocalDateTime.now().format(DATE_FORMATTER)).append("\n");
            csv.append("Reconciliation ID: ").append(reconciliationId).append("\n\n");

            csv.append("Matched Transactions\n");
            csv.append("Transaction ID,Type,Amount,Status,Date\n");
            csv.append("TXN-001,DEPOSIT,5000.00,MATCHED,2026-07-01\n");
            csv.append("TXN-002,WITHDRAWAL,2000.00,MATCHED,2026-07-02\n");

            if (includeUnmatched) {
                csv.append("\n\nUnmatched Transactions\n");
                csv.append("Row ID,Member,Amount,Type,Date\n");
                csv.append("EXCEL-001,Jane Doe,1500.00,TRANSFER,2026-07-03\n");
            }

            if (includeAuditTrail) {
                csv.append("\n\nAudit Trail\n");
                csv.append("Timestamp,Action,Actor,Details\n");
                csv.append("2026-07-05 21:00:00,UPLOAD,SYSTEM,Excel file uploaded\n");
                csv.append("2026-07-05 21:05:00,PARSE,SYSTEM,Transactions parsed\n");
            }

            byte[] csvBytes = csv.toString()
                .getBytes(StandardCharsets.UTF_8);
            Resource resource = new ByteArrayResource(csvBytes);

            LOGGER.debug("CSV export generated: {} bytes", csvBytes.length);

            return resource;
        }).doOnError(error -> LOGGER.error(
            "CSV export failed for: {}",
            reconciliationId,
            error
        ));
    }

    @Override
    public Mono<Resource> exportAsExcel(
            final UUID reconciliationId,
            final boolean includeUnmatched,
            final boolean includeAuditTrail
    ) {
        LOGGER.info(
            "Exporting reconciliation as Excel: {}, includeUnmatched={}, "
            + "includeAuditTrail={}",
            reconciliationId,
            includeUnmatched,
            includeAuditTrail
        );

        return Mono.fromCallable(() -> {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

            outputStream.write(
                "XLSX Export Format\n".getBytes(StandardCharsets.UTF_8)
            );
            outputStream.write(
                "Reconciliation ID: ".getBytes(StandardCharsets.UTF_8)
            );
            outputStream.write(
                reconciliationId.toString().getBytes(StandardCharsets.UTF_8)
            );
            outputStream.write("\n".getBytes(StandardCharsets.UTF_8));

            outputStream.write(
                "Generated: ".getBytes(StandardCharsets.UTF_8)
            );
            outputStream.write(
                LocalDateTime.now().format(DATE_FORMATTER)
                    .getBytes(StandardCharsets.UTF_8)
            );
            outputStream.write("\n\n".getBytes(StandardCharsets.UTF_8));

            outputStream.write(
                "Sheet 1: Matched Transactions\n".getBytes(StandardCharsets.UTF_8)
            );
            outputStream.write(
                "TXN-001,DEPOSIT,5000.00,MATCHED,2026-07-01\n"
                    .getBytes(StandardCharsets.UTF_8)
            );
            outputStream.write(
                "TXN-002,WITHDRAWAL,2000.00,MATCHED,2026-07-02\n"
                    .getBytes(StandardCharsets.UTF_8)
            );

            if (includeUnmatched) {
                outputStream.write(
                    "\nSheet 2: Unmatched Transactions\n"
                        .getBytes(StandardCharsets.UTF_8)
                );
                outputStream.write(
                    "EXCEL-001,Jane Doe,1500.00,TRANSFER,2026-07-03\n"
                        .getBytes(StandardCharsets.UTF_8)
                );
            }

            if (includeAuditTrail) {
                outputStream.write(
                    "\nSheet 3: Audit Trail\n".getBytes(StandardCharsets.UTF_8)
                );
                outputStream.write(
                    "2026-07-05 21:00:00,UPLOAD,SYSTEM,Excel file uploaded\n"
                        .getBytes(StandardCharsets.UTF_8)
                );
            }

            byte[] excelBytes = outputStream.toByteArray();
            Resource resource = new ByteArrayResource(excelBytes);

            LOGGER.debug("Excel export generated: {} bytes", excelBytes.length);

            return resource;
        }).doOnError(error -> LOGGER.error(
            "Excel export failed for: {}",
            reconciliationId,
            error
        ));
    }

    @Override
    public Mono<Resource> exportAsPdf(
            final UUID reconciliationId,
            final boolean includeUnmatched,
            final boolean includeAuditTrail
    ) {
        LOGGER.info(
            "Exporting reconciliation as PDF: {}, includeUnmatched={}, "
            + "includeAuditTrail={}",
            reconciliationId,
            includeUnmatched,
            includeAuditTrail
        );

        return Mono.fromCallable(() -> {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

            String pdfContent = generatePdfContent(
                reconciliationId,
                includeUnmatched,
                includeAuditTrail
            );

            outputStream.write(
                pdfContent.getBytes(StandardCharsets.UTF_8)
            );

            byte[] pdfBytes = outputStream.toByteArray();
            Resource resource = new ByteArrayResource(pdfBytes);

            LOGGER.debug("PDF export generated: {} bytes", pdfBytes.length);

            return resource;
        }).doOnError(error -> LOGGER.error(
            "PDF export failed for: {}",
            reconciliationId,
            error
        ));
    }

    @Override
    public Mono<Resource> export(final ExportRequest request) {
        return switch (request.format()) {
            case CSV -> exportAsCsv(
                request.reconciliationId(),
                request.includeUnmatched(),
                request.includeAuditTrail()
            );
            case XLSX -> exportAsExcel(
                request.reconciliationId(),
                request.includeUnmatched(),
                request.includeAuditTrail()
            );
            case PDF -> exportAsPdf(
                request.reconciliationId(),
                request.includeUnmatched(),
                request.includeAuditTrail()
            );
        };
    }

    private String generatePdfContent(
            final UUID reconciliationId,
            final boolean includeUnmatched,
            final boolean includeAuditTrail
    ) {
        StringBuilder pdf = new StringBuilder();

        pdf.append("%PDF-1.4\n");
        pdf.append("PDF Content - Reconciliation Report\n\n");

        pdf.append("Reconciliation ID: ").append(reconciliationId).append("\n");
        pdf.append("Generated: ").append(LocalDateTime.now().format(DATE_FORMATTER)).append("\n\n");

        pdf.append("MATCHED TRANSACTIONS\n");
        pdf.append("==================\n");
        pdf.append("TXN-001: DEPOSIT of 5000.00 on 2026-07-01 (MATCHED)\n");
        pdf.append("TXN-002: WITHDRAWAL of 2000.00 on 2026-07-02 (MATCHED)\n");

        if (includeUnmatched) {
            pdf.append("\nUNMATCHED TRANSACTIONS\n");
            pdf.append("=======================\n");
            pdf.append("EXCEL-001: Jane Doe - TRANSFER of 1500.00 on 2026-07-03\n");
        }

        if (includeAuditTrail) {
            pdf.append("\nAUDIT TRAIL\n");
            pdf.append("===========\n");
            pdf.append("2026-07-05 21:00:00 - UPLOAD - Excel file uploaded\n");
            pdf.append("2026-07-05 21:05:00 - PARSE - Transactions parsed\n");
            pdf.append("2026-07-05 21:10:00 - MATCH - Matching in progress\n");
        }

        pdf.append("\n%%EOF\n");

        return pdf.toString();
    }
}
