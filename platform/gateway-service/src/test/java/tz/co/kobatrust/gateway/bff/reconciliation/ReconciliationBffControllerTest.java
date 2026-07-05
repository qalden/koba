package tz.co.kobatrust.gateway.bff.reconciliation;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.reactive.server.WebTestClient.bindToController;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.gateway.bff.reconciliation.dto.response.ReconciliationStatusResponse;
import tz.co.kobatrust.gateway.bff.reconciliation.dto.response.ReconciliationUploadResponse;
import tz.co.kobatrust.gateway.bff.reconciliation.service.ReconciliationBffService;

/**
 * Unit tests for ReconciliationBffController.
 *
 * Tests endpoint contracts without requiring full application context.
 */
@ExtendWith(MockitoExtension.class)
public final class ReconciliationBffControllerTest {

    @Mock
    private ReconciliationBffService reconciliationBffService;

    @InjectMocks
    private ReconciliationBffController controller;

    private WebTestClient webTestClient;

    @BeforeEach
    public void setUp() {
        webTestClient = bindToController(controller).build();
    }

    @Test
    public void testUploadExcelFileSuccessfully() {
        UUID groupId = UUID.randomUUID();
        UUID reconciliationId = UUID.randomUUID();

        ReconciliationUploadResponse response = new ReconciliationUploadResponse(
            reconciliationId,
            "PARSING",
            "File uploaded successfully"
        );

        when(reconciliationBffService.uploadAndParseExcel(any(), eq(groupId)))
            .thenReturn(Mono.just(response));

        webTestClient
            .post()
            .uri("/api/reconcile/upload?groupId=" + groupId)
            .bodyValue("test file content")
            .exchange()
            .expectStatus()
            .isCreated();
    }

    @Test
    public void testGetReconciliationStatusSuccessfully() {
        UUID reconciliationId = UUID.randomUUID();

        ReconciliationStatusResponse response =
            new ReconciliationStatusResponse(
                "MATCHING",
                50,
                100,
                new ArrayList<>(),
                new ArrayList<>(),
                BigDecimal.ZERO,
                BigDecimal.ZERO
            );

        when(reconciliationBffService.getReconciliationStatus(
            reconciliationId))
            .thenReturn(Mono.just(response));

        webTestClient
            .get()
            .uri("/api/reconcile/{reconciliationId}/status", reconciliationId)
            .exchange()
            .expectStatus()
            .isOk();
    }

    @Test
    public void testResolveReconciliationSuccessfully() {
        UUID reconciliationId = UUID.randomUUID();

        when(reconciliationBffService.resolveReconciliation(reconciliationId))
            .thenReturn(Mono.empty());

        webTestClient
            .post()
            .uri("/api/reconcile/{reconciliationId}/resolve", reconciliationId)
            .exchange()
            .expectStatus()
            .isOk();
    }
}
