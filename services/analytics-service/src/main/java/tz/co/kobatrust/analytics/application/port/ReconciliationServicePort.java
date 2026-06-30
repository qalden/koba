package tz.co.kobatrust.analytics.application.port;

import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

public interface ReconciliationServicePort {

	record PoolData(
		UUID groupId,
		BigDecimal bookBalance,
		BigDecimal externalBalance,
		String status // PENDING, RESOLVED, APPROVED_WITH_OVERRIDE
	) {}

	Mono<PoolData> getCurrentPoolData(UUID groupId);
}
