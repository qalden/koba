package tz.co.kobatrust.identity_group.api.dto.request;

import java.math.BigDecimal;

public record CreateGroupRequest(
    String name,
    BigDecimal loanLimit,
    BigDecimal contributionAmount,
    BigDecimal interestRatePercent,
    BigDecimal penaltyPercent
) {}
