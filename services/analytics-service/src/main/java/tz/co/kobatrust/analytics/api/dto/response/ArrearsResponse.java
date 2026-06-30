package tz.co.kobatrust.analytics.api.dto.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ArrearsResponse(
	List<MemberArrearsData> memberArrears,
	BigDecimal totalOutstandingAcrossGroup
) {
	public record MemberArrearsData(
		UUID memberId,
		String memberName,
		BigDecimal totalOutstanding,
		int arrearsCount,
		int maxDaysOverdue
	) {}
}
