package tz.co.kobatrust.loan.api.dto.request;

import java.util.UUID;

/**
 * Request DTO for listing loans.
 *
 * @param groupId the group identifier to filter loans by
 */
public record ListLoansRequest(UUID groupId) { }

