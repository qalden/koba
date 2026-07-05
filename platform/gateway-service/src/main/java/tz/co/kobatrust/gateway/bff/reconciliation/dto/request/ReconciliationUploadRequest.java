package tz.co.kobatrust.gateway.bff.reconciliation.dto.request;

import java.util.UUID;

/**
 * Request to upload and parse Excel file for reconciliation.
 */
public record ReconciliationUploadRequest(
    UUID groupId,
    String fileName,
    byte[] fileContent
) {}
