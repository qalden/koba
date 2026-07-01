package tz.co.kobatrust.analytics.infrastructure.external;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analytics.application.port.LedgerServicePort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Component
public class LedgerServiceAdapter implements LedgerServicePort {

	private static final Logger log = LoggerFactory.getLogger(LedgerServiceAdapter.class);

	private final WebClient webClient;
	private final String ledgerServiceUrl;

	public LedgerServiceAdapter(
		WebClient webClient,
		@Value("${services.ledger.url:http://ledger-service:8082}") String ledgerServiceUrl
	) {
		this.webClient = webClient;
		this.ledgerServiceUrl = ledgerServiceUrl;
	}

	@Override
	public Flux<TransactionData> findTransactionsByGroupId(UUID groupId) {
		String traceId = MDC.get("X-Trace-ID");
		log.debug("Fetching transactions for groupId: {} [traceId: {}]", groupId, traceId);

		return webClient.get()
			.uri(uriBuilder -> uriBuilder
				.path(ledgerServiceUrl + "/api/ledger/groups/{groupId}/transactions")
				.build(groupId))
			.retrieve()
			.onStatus(
				status -> status.equals(HttpStatus.NOT_FOUND),
				response -> Mono.error(new IllegalArgumentException("Group not found: " + groupId))
			)
			.bodyToFlux(TransactionDataDto.class)
			.map(dto -> new TransactionData(
				dto.id,
				dto.memberId,
				dto.groupId,
				dto.type,
				dto.amount,
				dto.recordedDate
			))
			.doOnNext(tx -> log.debug("Received transaction: {}", tx.id()))
			.onErrorResume(e -> {
				log.warn("Failed to fetch transactions from ledger-service, returning empty flux", e);
				return Flux.empty();
			});
	}

	@Override
	public Flux<TransactionData> findTransactionsByMemberId(UUID groupId, UUID memberId) {
		String traceId = MDC.get("X-Trace-ID");
		log.debug("Fetching transactions for groupId: {}, memberId: {} [traceId: {}]", groupId, memberId, traceId);

		return webClient.get()
			.uri(uriBuilder -> uriBuilder
				.path(ledgerServiceUrl + "/api/ledger/groups/{groupId}/members/{memberId}/transactions")
				.build(groupId, memberId))
			.retrieve()
			.onStatus(
				status -> status.equals(HttpStatus.NOT_FOUND),
				response -> Mono.error(new IllegalArgumentException("Member or group not found"))
			)
			.bodyToFlux(TransactionDataDto.class)
			.map(dto -> new TransactionData(
				dto.id,
				dto.memberId,
				dto.groupId,
				dto.type,
				dto.amount,
				dto.recordedDate
			))
			.doOnNext(tx -> log.debug("Received transaction: {}", tx.id()))
			.onErrorResume(e -> {
				log.warn("Failed to fetch member transactions from ledger-service, returning empty flux", e);
				return Flux.empty();
			});
	}

	@Override
	public Mono<BigDecimal> getGroupBalance(UUID groupId) {
		String traceId = MDC.get("X-Trace-ID");
		log.debug("Fetching group balance for groupId: {} [traceId: {}]", groupId, traceId);

		return webClient.get()
			.uri(uriBuilder -> uriBuilder
				.path(ledgerServiceUrl + "/api/ledger/groups/{groupId}/balance")
				.build(groupId))
			.retrieve()
			.onStatus(
				status -> status.equals(HttpStatus.NOT_FOUND),
				response -> Mono.error(new IllegalArgumentException("Group not found: " + groupId))
			)
			.bodyToMono(BalanceDto.class)
			.map(dto -> dto.balance)
			.doOnNext(balance -> log.debug("Received group balance: {}", balance))
			.onErrorResume(e -> {
				log.warn("Failed to fetch group balance from ledger-service, returning zero", e);
				return Mono.just(BigDecimal.ZERO);
			});
	}

	// DTOs for deserialization
	private record TransactionDataDto(
		UUID id,
		UUID memberId,
		UUID groupId,
		String type,
		BigDecimal amount,
		LocalDate recordedDate
	) {}

	private record BalanceDto(
		BigDecimal balance
	) {}
}
