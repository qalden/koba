package tz.co.kobatrust.loan.api.dto.request;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Request DTO for marking a loan as overdue.
 */
public record MarkOverdueRequest(UUID id, LocalDate asOf) { }

