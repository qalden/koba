package tz.co.kobatrust.loan.api.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Request DTO for creating a loan.
 */
public record CreateLoanRequest(
    UUID borrowerId,
    UUID groupId,
    BigDecimal principal,
    BigDecimal interestRatePercent,
    int cycleDays,
    LocalDate disbursementDate,
    LocalDate endDate,
    BigDecimal penaltyFlatFee,
    BigDecimal penaltyPercentage
) { }

