package tz.co.kobatrust.loan.api.dto.request;

import java.util.UUID;

/**
 * Request DTO for getting a loan.
 *
 * @param id the loan identifier to retrieve
 */
public record GetLoanRequest(UUID id) { }

