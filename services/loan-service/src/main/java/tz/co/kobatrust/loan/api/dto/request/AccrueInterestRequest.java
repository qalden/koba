package tz.co.kobatrust.loan.api.dto.request;

import java.util.UUID;

public record AccrueInterestRequest(UUID id, int cycle) {}
