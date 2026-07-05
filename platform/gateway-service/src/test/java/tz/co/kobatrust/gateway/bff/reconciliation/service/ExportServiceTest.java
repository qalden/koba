package tz.co.kobatrust.gateway.bff.reconciliation.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import tz.co.kobatrust.gateway.bff.reconciliation.dto.request.ExportRequest;

/**
 * Unit tests for ExportService.
 *
 * Verifies export functionality for CSV, XLSX, and PDF formats.
 */
public final class ExportServiceTest {

    private ExportService exportService;
    private UUID reconciliationId;

    @BeforeEach
    public void setUp() {
        exportService = new ExportServiceImpl();
        reconciliationId = UUID.randomUUID();
    }

    @Test
    public void testExportAsCsv() {
        Resource resource = exportService.exportAsCsv(
            reconciliationId,
            false,
            false
        ).block();

        assertNotNull(resource);
        assertTrue(resource.exists());
    }

    @Test
    public void testExportAsCsvWithUnmatched() {
        Resource resource = exportService.exportAsCsv(
            reconciliationId,
            true,
            false
        ).block();

        assertNotNull(resource);
        assertTrue(resource.exists());
    }

    @Test
    public void testExportAsCsvWithAuditTrail() {
        Resource resource = exportService.exportAsCsv(
            reconciliationId,
            false,
            true
        ).block();

        assertNotNull(resource);
        assertTrue(resource.exists());
    }

    @Test
    public void testExportAsExcel() {
        Resource resource = exportService.exportAsExcel(
            reconciliationId,
            false,
            false
        ).block();

        assertNotNull(resource);
        assertTrue(resource.exists());
    }

    @Test
    public void testExportAsExcelWithAllOptions() {
        Resource resource = exportService.exportAsExcel(
            reconciliationId,
            true,
            true
        ).block();

        assertNotNull(resource);
        assertTrue(resource.exists());
    }

    @Test
    public void testExportAsPdf() {
        Resource resource = exportService.exportAsPdf(
            reconciliationId,
            false,
            false
        ).block();

        assertNotNull(resource);
        assertTrue(resource.exists());
    }

    @Test
    public void testExportAsPdfWithAllOptions() {
        Resource resource = exportService.exportAsPdf(
            reconciliationId,
            true,
            true
        ).block();

        assertNotNull(resource);
        assertTrue(resource.exists());
    }

    @Test
    public void testExportRequestCsv() {
        ExportRequest request = new ExportRequest(
            reconciliationId,
            ExportRequest.ExportFormat.CSV,
            false,
            false
        );

        Resource resource = exportService.export(request).block();

        assertNotNull(resource);
        assertTrue(resource.exists());
    }

    @Test
    public void testExportRequestExcel() {
        ExportRequest request = new ExportRequest(
            reconciliationId,
            ExportRequest.ExportFormat.XLSX,
            true,
            true
        );

        Resource resource = exportService.export(request).block();

        assertNotNull(resource);
        assertTrue(resource.exists());
    }

    @Test
    public void testExportRequestPdf() {
        ExportRequest request = new ExportRequest(
            reconciliationId,
            ExportRequest.ExportFormat.PDF,
            false,
            true
        );

        Resource resource = exportService.export(request).block();

        assertNotNull(resource);
        assertTrue(resource.exists());
    }

    @Test
    public void testExportFormatMimeTypes() {
        assertTrue(ExportRequest.ExportFormat.CSV.getMimeType()
            .contains("text/csv"));
        assertTrue(ExportRequest.ExportFormat.XLSX.getMimeType()
            .contains("spreadsheetml"));
        assertTrue(ExportRequest.ExportFormat.PDF.getMimeType()
            .contains("pdf"));
    }

    @Test
    public void testExportFormatFileExtensions() {
        assertEquals(".csv", ExportRequest.ExportFormat.CSV.getFileExtension());
        assertEquals(".xlsx", ExportRequest.ExportFormat.XLSX.getFileExtension());
        assertEquals(".pdf", ExportRequest.ExportFormat.PDF.getFileExtension());
    }
}
