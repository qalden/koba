package tz.co.kobatrust.ledger.api.dto.request;

import java.time.LocalDate;
import java.util.UUID;

public record GetBalanceRequest(
    UUID groupId,
    LocalDate asOf
) {}
