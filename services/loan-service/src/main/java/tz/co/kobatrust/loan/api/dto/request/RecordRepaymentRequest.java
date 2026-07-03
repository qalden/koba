package tz.co.kobatrust.loan.api.dto.request;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Request DTO for recording a loan repayment.
 *
 * @param id the loan identifier
 * @param amount the repayment amount (TZS)
 * @param description optional description of the repayment
 */
public record RecordRepaymentRequest(
    UUID id,
    BigDecimal amount,
    String description
) { }
