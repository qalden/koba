package tz.co.kobatrust.identity_group.api.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record GroupResponse(
    UUID id,
    String name,
    BigDecimal loanLimit,
    BigDecimal contributionAmount,
    BigDecimal interestRatePercent,
    BigDecimal penaltyPercent
) {}
