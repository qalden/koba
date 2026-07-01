package tz.co.kobatrust.analytics.infrastructure.external;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analytics.application.port.ReconciliationServicePort;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class ReconciliationServiceAdapter implements ReconciliationServicePort {

	private static final Logger log = LoggerFactory.getLogger(ReconciliationServiceAdapter.class);

	private final WebClient webClient;
	private final String reconciliationServiceUrl;

	public ReconciliationServiceAdapter(
		WebClient webClient,
		@Value("${services.reconciliation.url:http://reconciliation-service:8086}") String reconciliationServiceUrl
	) {
		this.webClient = webClient;
		this.reconciliationServiceUrl = reconciliationServiceUrl;
	}

	@Override
	public Mono<PoolData> getCurrentPoolData(UUID groupId) {
		String traceId = MDC.get("X-Trace-ID");
		log.debug("Fetching pool data for groupId: {} [traceId: {}]", groupId, traceId);

		return webClient.get()
			.uri(uriBuilder -> uriBuilder
				.path(reconciliationServiceUrl + "/api/reconciliation/groups/{groupId}/pool")
				.build(groupId))
			.retrieve()
			.onStatus(
				status -> status.equals(HttpStatus.NOT_FOUND),
				response -> Mono.error(new IllegalArgumentException("Group not found: " + groupId))
			)
			.bodyToMono(PoolDataDto.class)
			.map(dto -> new PoolData(
				dto.groupId,
				dto.bookBalance,
				dto.externalBalance,
				dto.status
			))
			.doOnNext(pool -> log.debug("Received pool data: bookBalance={}, status={}", pool.bookBalance(), pool.status()))
			.onErrorResume(e -> {
				log.warn("Failed to fetch pool data from reconciliation-service, returning default", e);
				return Mono.just(new PoolData(groupId, BigDecimal.ZERO, BigDecimal.ZERO, "UNKNOWN"));
			});
	}

	// DTO for deserialization
	private record PoolDataDto(
		UUID groupId,
		BigDecimal bookBalance,
		BigDecimal externalBalance,
		String status
	) {}
}
