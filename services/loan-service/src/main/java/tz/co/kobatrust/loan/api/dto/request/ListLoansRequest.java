package tz.co.kobatrust.loan.api.dto.request;

import java.util.UUID;

/**
 * Request DTO for listing loans.
 */
public record ListLoansRequest(UUID groupId) { }

