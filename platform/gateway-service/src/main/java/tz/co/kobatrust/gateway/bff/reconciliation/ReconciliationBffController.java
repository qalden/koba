package tz.co.kobatrust.gateway.bff.reconciliation;

import java.util.UUID;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.gateway.bff.reconciliation.dto.request.ReconciliationUploadRequest;
import tz.co.kobatrust.gateway.bff.reconciliation.dto.response.ReconciliationAuditResponse;
import tz.co.kobatrust.gateway.bff.reconciliation.dto.response.ReconciliationStatusResponse;
import tz.co.kobatrust.gateway.bff.reconciliation.dto.response.ReconciliationUploadResponse;
import tz.co.kobatrust.gateway.bff.reconciliation.service.ReconciliationBffService;

/**
 * BFF Controller for reconciliation operations.
 *
 * Handles Excel file uploads, reconciliation status tracking, and variance
 * resolution orchestration. Provides client-tailored responses for the React
 * frontend.
 *
 * Endpoints:
 * - POST /api/reconcile/upload (multipart file upload)
 * - GET /api/reconcile/status/{reconciliationId}
 * - POST /api/reconcile/resolve/{reconciliationId}
 * - GET /api/reconcile/audit/{reconciliationId}
 */
@RestController
@RequestMapping("/api/reconcile")
public final class ReconciliationBffController {

    private final ReconciliationBffService reconciliationBffService;

    public ReconciliationBffController(
            final ReconciliationBffService reconciliationBffService
    ) {
        this.reconciliationBffService = reconciliationBffService;
    }

    /**
     * POST /api/reconcile/upload
     * Upload Excel file for reconciliation.
     * Stores file, parses transactions, and initiates matching workflow.
     *
     * @param file the Excel file part
     * @param groupId the group ID
     * @return Mono with upload response containing reconciliation ID
     */
    @PostMapping(
        path = "/upload",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    @PreAuthorize("hasRole('TREASURER') or hasRole('ADMIN')")
    public Mono<ResponseEntity<ReconciliationUploadResponse>> uploadExcelFile(
            @RequestPart final FilePart file,
            @RequestParam final UUID groupId
    ) {
        return reconciliationBffService
            .uploadAndParseExcel(file, groupId)
            .map(response -> ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(response));
    }

    /**
     * GET /api/reconcile/status/{reconciliationId}
     * Get current reconciliation status with matched/unmatched transaction
     * counts and variance.
     *
     * @param reconciliationId the reconciliation cycle ID
     * @return Mono with status response
     */
    @GetMapping("/{reconciliationId}/status")
    @PreAuthorize("hasRole('TREASURER') or hasRole('ADMIN')")
    public Mono<ResponseEntity<ReconciliationStatusResponse>>
            getReconciliationStatus(
            @PathVariable final UUID reconciliationId
    ) {
        return reconciliationBffService
            .getReconciliationStatus(reconciliationId)
            .map(ResponseEntity::ok);
    }

    /**
     * POST /api/reconcile/{reconciliationId}/resolve
     * Resolve variance by applying matched transactions and manual
     * corrections.
     *
     * @param reconciliationId the reconciliation cycle ID
     * @return Mono indicating successful resolution
     */
    @PostMapping("/{reconciliationId}/resolve")
    @PreAuthorize("hasRole('TREASURER') or hasRole('ADMIN')")
    public Mono<ResponseEntity<Void>> resolveReconciliation(
            @PathVariable final UUID reconciliationId
    ) {
        return reconciliationBffService
            .resolveReconciliation(reconciliationId)
            .then(Mono.just(ResponseEntity.ok().<Void>build()));
    }

    /**
     * GET /api/reconcile/{reconciliationId}/audit
     * Retrieve audit trail for reconciliation cycle.
     *
     * @param reconciliationId the reconciliation cycle ID
     * @return Mono with audit trail entries
     */
    @GetMapping("/{reconciliationId}/audit")
    @PreAuthorize("hasRole('TREASURER') or hasRole('ADMIN')")
    public Mono<ResponseEntity<ReconciliationAuditResponse>> getAuditTrail(
            @PathVariable final UUID reconciliationId
    ) {
        return reconciliationBffService
            .getAuditTrail(reconciliationId)
            .map(ResponseEntity::ok);
    }
}
