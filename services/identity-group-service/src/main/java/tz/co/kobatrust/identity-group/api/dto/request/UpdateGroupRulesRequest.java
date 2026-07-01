package tz.co.kobatrust.identity_group.api.dto.request;

import java.math.BigDecimal;
import java.util.UUID;

public record UpdateGroupRulesRequest(
    UUID groupId,
    BigDecimal contributionAmount,
    BigDecimal interestRatePercent,
    BigDecimal penaltyPercentPerCycle,
    int cycleDays,
    BigDecimal loanLimit
) {}
