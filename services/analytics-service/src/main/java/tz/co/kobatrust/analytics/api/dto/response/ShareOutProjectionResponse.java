package tz.co.kobatrust.analytics.api.dto.response;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ShareOutProjectionResponse(
	BigDecimal currentPoolBalance,
	List<ProjectedShareOutData> projections
) {
	public record ProjectedShareOutData(
		UUID memberId,
		String memberName,
		BigDecimal expectedFutureContributions,
		BigDecimal projectedShareOutAmount
	) {}
}
