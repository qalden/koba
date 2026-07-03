package tz.co.kobatrust.loan.api.dto.request;

import java.util.UUID;

/**
 * Request DTO for listing loans.
 *
 * @param groupId the group identifier to filter loans by
 * @param status optional loan status filter
 * @param borrowerId optional borrower ID filter
 */
public record ListLoansRequest(UUID groupId, String status, UUID borrowerId) { }

