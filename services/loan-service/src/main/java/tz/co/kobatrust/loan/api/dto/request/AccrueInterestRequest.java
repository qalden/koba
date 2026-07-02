package tz.co.kobatrust.loan.api.dto.request;

import java.util.UUID;

/**
 * Request DTO for accruing interest.
 */
public record AccrueInterestRequest(UUID id, int cycle) { }

