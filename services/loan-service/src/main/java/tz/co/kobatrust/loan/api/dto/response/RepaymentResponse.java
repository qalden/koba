package tz.co.kobatrust.loan.api.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Response DTO for loan repayment data.
 *
 * @param loanId the loan identifier
 * @param borrowerId the member who repaid the loan
 * @param amountRepaid the amount repaid (TZS)
 * @param repaidAt the date and time of the repayment
 * @param newOutstandingBalance the outstanding balance after repayment (TZS)
 * @param description optional description of the repayment
 */
public record RepaymentResponse(
    UUID loanId,
    UUID borrowerId,
    BigDecimal amountRepaid,
    LocalDateTime repaidAt,
    BigDecimal newOutstandingBalance,
    String description
) { }
