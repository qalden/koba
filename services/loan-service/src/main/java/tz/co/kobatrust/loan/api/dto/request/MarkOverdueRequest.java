package tz.co.kobatrust.loan.api.dto.request;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Request DTO for marking a loan as overdue.
 *
 * @param id the loan identifier
 * @param asOf the date as of which to mark the loan overdue
 */
public record MarkOverdueRequest(UUID id, LocalDate asOf) { }

