package tz.co.kobatrust.analytics.api.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LoanFunnelResponse(
	int requestedCount,
	int approvedCount,
	int disbursedCount,
	BigDecimal approvalRate,
	BigDecimal disbursementRate,
	LocalDateTime asOf
) {}
