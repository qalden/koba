package tz.co.kobatrust.loan.api.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import tz.co.kobatrust.loan.domain.value.LoanStatus;

/**
 * Response DTO for loan data.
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

