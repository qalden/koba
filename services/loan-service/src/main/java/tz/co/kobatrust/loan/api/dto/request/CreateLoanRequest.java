package tz.co.kobatrust.loan.api.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Request DTO for creating a loan.
 *
 * @param borrowerId the member who will borrow the loan
 * @param groupId the group the loan belongs to
 * @param principal the principal amount to lend (TZS)
 * @param interestRatePercent monthly interest rate percentage (5.0 for 5%)
 * @param cycleDays the interest cycle in days (typically 30)
 * @param disbursementDate the date the loan will be disbursed
 * @param endDate the maturity date of the loan
 * @param penaltyFlatFee the flat fee penalty for overdue loans (TZS)
 * @param penaltyPercentage the percentage-based penalty for overdue loans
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

