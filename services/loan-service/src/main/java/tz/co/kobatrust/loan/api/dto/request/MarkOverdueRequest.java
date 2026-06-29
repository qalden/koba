package tz.co.kobatrust.loan.api.dto.request;

import java.time.LocalDate;
import java.util.UUID;

public record MarkOverdueRequest(UUID id, LocalDate asOf) {}
