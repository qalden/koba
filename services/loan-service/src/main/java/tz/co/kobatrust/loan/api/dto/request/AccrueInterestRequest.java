package tz.co.kobatrust.loan.api.dto.request;

import java.util.UUID;

/**
 * Request DTO for accruing interest.
 *
 * @param id the loan identifier
 * @param cycle the interest cycle number
 */
public record AccrueInterestRequest(UUID id, int cycle) { }

