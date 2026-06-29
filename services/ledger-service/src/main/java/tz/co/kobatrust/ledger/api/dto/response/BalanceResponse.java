package tz.co.kobatrust.ledger.api.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record BalanceResponse(
    UUID groupId,
    BigDecimal balance,
    LocalDate asOf
) {}
