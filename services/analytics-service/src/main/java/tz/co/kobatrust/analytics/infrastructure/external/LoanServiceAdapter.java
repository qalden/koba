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
import tz.co.kobatrust.analytics.application.port.LoanServicePort;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Component
public class LoanServiceAdapter implements LoanServicePort {

	private static final Logger log = LoggerFactory.getLogger(LoanServiceAdapter.class);

	private final WebClient webClient;
	private final String loanServiceUrl;

	public LoanServiceAdapter(
		WebClient webClient,
		@Value("${services.loan.url:http://loan-service:8084}") String loanServiceUrl
	) {
		this.webClient = webClient;
		this.loanServiceUrl = loanServiceUrl;
	}

	@Override
	public Flux<LoanData> findLoansByGroupId(UUID groupId) {
		String traceId = MDC.get("X-Trace-ID");
		log.debug("Fetching loans for groupId: {} [traceId: {}]", groupId, traceId);

		return webClient.get()
			.uri(uriBuilder -> uriBuilder
				.path(loanServiceUrl + "/api/loans")
				.queryParam("groupId", groupId)
				.build()
			)
			.retrieve()
			.onStatus(
				status -> status.equals(HttpStatus.NOT_FOUND),
				response -> Mono.error(new IllegalArgumentException("Group not found: " + groupId))
			)
			.bodyToFlux(LoanDataDto.class)
			.map(this::mapToLoanData)
			.doOnNext(loan -> log.debug("Received loan: {}", loan.id()))
			.onErrorResume(e -> {
				log.warn("Failed to fetch loans from loan-service, returning empty flux", e);
				return Flux.empty();
			});
	}

	@Override
	public Flux<LoanData> findLoansByBorrowerId(UUID borrowerId) {
		String traceId = MDC.get("X-Trace-ID");
		log.debug("Fetching loans for borrowerId: {} [traceId: {}]", borrowerId, traceId);

		return webClient.get()
			.uri(uriBuilder -> uriBuilder
				.path(loanServiceUrl + "/api/loans")
				.queryParam("borrowerId", borrowerId)
				.build()
			)
			.retrieve()
			.onStatus(
				status -> status.equals(HttpStatus.NOT_FOUND),
				response -> Mono.error(new IllegalArgumentException("Borrower not found: " + borrowerId))
			)
			.bodyToFlux(LoanDataDto.class)
			.map(this::mapToLoanData)
			.doOnNext(loan -> log.debug("Received loan: {}", loan.id()))
			.onErrorResume(e -> {
				log.warn("Failed to fetch loans from loan-service, returning empty flux", e);
				return Flux.empty();
			});
	}

	@Override
	public Flux<LoanData> findLoansByStatus(String status) {
		String traceId = MDC.get("X-Trace-ID");
		log.debug("Fetching loans by status: {} [traceId: {}]", status, traceId);

		return webClient.get()
			.uri(uriBuilder -> uriBuilder
				.path(loanServiceUrl + "/api/loans")
				.queryParam("status", status)
				.build()
			)
			.retrieve()
			.bodyToFlux(LoanDataDto.class)
			.map(this::mapToLoanData)
			.doOnNext(loan -> log.debug("Received loan: {}", loan.id()))
			.onErrorResume(e -> {
				log.warn("Failed to fetch loans from loan-service, returning empty flux", e);
				return Flux.empty();
			});
	}

	private LoanData mapToLoanData(LoanDataDto dto) {
		return new LoanData(
			dto.id,
			dto.borrowerId,
			dto.groupId,
			dto.principal,
			dto.status,
			dto.disbursementDate,
			dto.endDate,
			dto.totalInterestDue,
			dto.totalPenaltiesDue
		);
	}

	// DTO for deserialization
	private record LoanDataDto(
		UUID id,
		UUID borrowerId,
		UUID groupId,
		BigDecimal principal,
		String status,
		LocalDate disbursementDate,
		LocalDate endDate,
		BigDecimal totalInterestDue,
		BigDecimal totalPenaltiesDue
	) {}
}
