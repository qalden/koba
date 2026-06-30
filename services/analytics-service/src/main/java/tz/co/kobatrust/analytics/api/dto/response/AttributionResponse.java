package tz.co.kobatrust.analytics.api.dto.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record AttributionResponse(
	List<MemberAttributionData> memberAttribution
) {
	public record MemberAttributionData(
		UUID memberId,
		String memberName,
		BigDecimal totalContributions,
		BigDecimal totalInterestEarned,
		BigDecimal totalLoansRequested,
		BigDecimal totalLoansDisbursed,
		BigDecimal totalRepaid,
		BigDecimal totalPenalties,
		BigDecimal netPosition
	) {}
}
