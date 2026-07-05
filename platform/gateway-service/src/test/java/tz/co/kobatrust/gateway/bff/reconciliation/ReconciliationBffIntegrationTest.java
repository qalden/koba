package tz.co.kobatrust.gateway.bff.reconciliation;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.gateway.bff.reconciliation.dto.request.ExportRequest;
import tz.co.kobatrust.gateway.bff.reconciliation.service.ExportService;
import tz.co.kobatrust.gateway.bff.reconciliation.service.ReconciliationBffService;

/**
 * Integration tests for reconciliation BFF endpoints.
 *
 * Tests controller contracts with mocked services,
 * verifying request/response handling and content types.
 */
@ExtendWith(MockitoExtension.class)
public final class ReconciliationBffIntegrationTest {

    @Mock
    private ReconciliationBffService reconciliationBffService;

    @Mock
    private ExportService exportService;

    @InjectMocks
    private ReconciliationBffController controller;

    private WebTestClient webTestClient;
    private UUID reconciliationId;

    @BeforeEach
    public void setUp() {
        webTestClient = WebTestClient
            .bindToController(controller)
            .build();
        reconciliationId = UUID.randomUUID();
    }

    @Test
    public void testExportAsCsv() {
        String csvContent = "Transaction ID,Amount\nTXN-001,5000";
        Resource csvResource = new ByteArrayResource(
            csvContent.getBytes()
        );

        when(exportService.export(any(ExportRequest.class)))
            .thenReturn(Mono.just(csvResource));

        webTestClient
            .post()
            .uri("/api/reconcile/export")
            .bodyValue(new ExportRequest(
                reconciliationId,
                ExportRequest.ExportFormat.CSV,
                false,
                false
            ))
            .exchange()
            .expectStatus()
            .isOk()
            .expectHeader()
            .contentType("text/csv");
    }

    @Test
    public void testExportAsExcel() {
        byte[] excelContent = "XLSX Binary Content".getBytes();
        Resource excelResource = new ByteArrayResource(excelContent);

        when(exportService.export(any(ExportRequest.class)))
            .thenReturn(Mono.just(excelResource));

        webTestClient
            .post()
            .uri("/api/reconcile/export")
            .bodyValue(new ExportRequest(
                reconciliationId,
                ExportRequest.ExportFormat.XLSX,
                true,
                true
            ))
            .exchange()
            .expectStatus()
            .isOk()
            .expectHeader()
            .contentTypeCompatibleWith("application/vnd.openxmlformats"
                + "-officedocument.spreadsheetml.sheet");
    }

    @Test
    public void testExportAsPdf() {
        byte[] pdfContent = "%PDF-1.4\nPDF Content".getBytes();
        Resource pdfResource = new ByteArrayResource(pdfContent);

        when(exportService.export(any(ExportRequest.class)))
            .thenReturn(Mono.just(pdfResource));

        webTestClient
            .post()
            .uri("/api/reconcile/export")
            .bodyValue(new ExportRequest(
                reconciliationId,
                ExportRequest.ExportFormat.PDF,
                false,
                true
            ))
            .exchange()
            .expectStatus()
            .isOk()
            .expectHeader()
            .contentType("application/pdf");
    }

    @Test
    public void testExportGetWithQueryParameters() {
        Resource csvResource = new ByteArrayResource(
            "CSV data".getBytes()
        );

        when(exportService.export(any(ExportRequest.class)))
            .thenReturn(Mono.just(csvResource));

        webTestClient
            .get()
            .uri("/api/reconcile/{id}/export?format=CSV"
                + "&includeUnmatched=true&includeAuditTrail=false",
                reconciliationId)
            .exchange()
            .expectStatus()
            .isOk()
            .expectHeader()
            .contentType("text/csv");
    }

    @Test
    public void testExportContentDispositionHeader() {
        Resource resource = new ByteArrayResource("data".getBytes());

        when(exportService.export(any(ExportRequest.class)))
            .thenReturn(Mono.just(resource));

        webTestClient
            .post()
            .uri("/api/reconcile/export")
            .bodyValue(new ExportRequest(
                reconciliationId,
                ExportRequest.ExportFormat.CSV,
                false,
                false
            ))
            .exchange()
            .expectStatus()
            .isOk()
            .expectHeader()
            .exists("Content-Disposition");
    }

    @Test
    public void testExportWithAllOptionsEnabled() {
        Resource resource = new ByteArrayResource(
            "Full report data".getBytes()
        );

        when(exportService.export(any(ExportRequest.class)))
            .thenReturn(Mono.just(resource));

        webTestClient
            .post()
            .uri("/api/reconcile/export")
            .bodyValue(new ExportRequest(
                reconciliationId,
                ExportRequest.ExportFormat.XLSX,
                true,
                true
            ))
            .exchange()
            .expectStatus()
            .isOk();
    }

    @Test
    public void testExportDefaultOptions() {
        Resource resource = new ByteArrayResource("data".getBytes());

        when(exportService.export(any(ExportRequest.class)))
            .thenReturn(Mono.just(resource));

        webTestClient
            .post()
            .uri("/api/reconcile/export")
            .bodyValue(new ExportRequest(
                reconciliationId,
                ExportRequest.ExportFormat.CSV,
                false,
                false
            ))
            .exchange()
            .expectStatus()
            .isOk();
    }

    @Test
    public void testExportFileNameFormat() {
        Resource resource = new ByteArrayResource("data".getBytes());

        when(exportService.export(any(ExportRequest.class)))
            .thenReturn(Mono.just(resource));

        webTestClient
            .post()
            .uri("/api/reconcile/export")
            .bodyValue(new ExportRequest(
                reconciliationId,
                ExportRequest.ExportFormat.CSV,
                false,
                false
            ))
            .exchange()
            .expectStatus()
            .isOk()
            .expectHeader()
            .value("Content-Disposition", disposition -> {
                assertTrue(disposition.contains("reconciliation-"));
                assertTrue(disposition.contains(".csv"));
            })
            .expectHeader()
            .value("Content-Disposition", disposition ->
                assertTrue(disposition.contains(reconciliationId.toString())));
    }
}
