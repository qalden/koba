package tz.co.kobatrust.gateway.bff.reconciliation.service;

import java.util.UUID;
import org.springframework.http.codec.multipart.FilePart;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.gateway.bff.reconciliation.dto.response.ReconciliationStatusResponse;
import tz.co.kobatrust.gateway.bff.reconciliation.dto.response.ReconciliationUploadResponse;
import tz.co.kobatrust.gateway.bff.reconciliation.dto.response.ReconciliationAuditResponse;

/**
 * Service for handling reconciliation BFF operations.
 *
 * Orchestrates:
 * - Excel file upload and parsing
 * - Transaction matching between Excel and system
 * - Variance computation and resolution
 * - Audit trail generation
 */
public interface ReconciliationBffService {

    /**
     * Upload and parse Excel file for reconciliation.
     * Initiates parsing pipeline and returns reconciliation ID.
     *
     * @param file the Excel file part
     * @param groupId the group ID
     * @return Mono with upload response
     */
    Mono<ReconciliationUploadResponse> uploadAndParseExcel(
        FilePart file,
        UUID groupId
    );

    /**
     * Get current reconciliation status.
     *
     * @param reconciliationId the reconciliation cycle ID
     * @return Mono with status response
     */
    Mono<ReconciliationStatusResponse> getReconciliationStatus(
        UUID reconciliationId
    );

    /**
     * Resolve reconciliation by applying matched transactions.
     *
     * @param reconciliationId the reconciliation cycle ID
     * @return Mono indicating completion
     */
    Mono<Void> resolveReconciliation(UUID reconciliationId);

    /**
     * Get audit trail for reconciliation.
     *
     * @param reconciliationId the reconciliation cycle ID
     * @return Mono with audit response
     */
    Mono<ReconciliationAuditResponse> getAuditTrail(UUID reconciliationId);
}
