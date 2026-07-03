package tz.co.kobatrust.loan.api.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import tz.co.kobatrust.loan.domain.value.LoanStatus;

/**
 * Response DTO for loan data.
 *
 * @param id the unique loan identifier
 * @param borrowerId the member who borrowed the loan
 * @param groupId the group the loan belongs to
 * @param principal the principal amount borrowed (TZS)
 * @param interestRatePercent monthly interest rate percentage (5.0 for 5%)
 * @param cycleDays the interest cycle in days (typically 30)
 * @param disbursementDate the date the loan was disbursed
 * @param endDate the original maturity date
 * @param totalInterestDue the total interest accrued and unpaid (TZS)
 * @param totalPenaltiesDue the total penalties assessed and unpaid (TZS)
 * @param totalRepaid the total amount repaid by borrower (TZS)
 * @param status the current loan status
 * @param daysOverdue the number of days past end date (0 if not overdue)
 */
public record LoanResponse(
    UUID id,
    UUID borrowerId,
    UUID groupId,
    BigDecimal principal,
    BigDecimal interestRatePercent,
    int cycleDays,
    LocalDate disbursementDate,
    LocalDate endDate,
    BigDecimal totalInterestDue,
    BigDecimal totalPenaltiesDue,
    BigDecimal totalRepaid,
    LoanStatus status,
    int daysOverdue
) { }

