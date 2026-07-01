package tz.co.kobatrust.analytics.application.usecase;

import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analytics.api.dto.request.GetAttributionRequest;
import tz.co.kobatrust.analytics.api.dto.response.AttributionResponse;
import tz.co.kobatrust.analytics.application.port.IdentityServicePort;
import tz.co.kobatrust.analytics.application.port.LedgerServicePort;
import tz.co.kobatrust.analytics.domain.service.AttributionService;

import java.util.Map;
import java.util.UUID;

@Service
public class GetAttributionUseCase {

	private final LedgerServicePort ledgerServicePort;
	private final AttributionService attributionService;
	private final IdentityServicePort identityServicePort;

	public GetAttributionUseCase(
		LedgerServicePort ledgerServicePort,
		AttributionService attributionService,
		IdentityServicePort identityServicePort
	) {
		this.ledgerServicePort = ledgerServicePort;
		this.attributionService = attributionService;
		this.identityServicePort = identityServicePort;
	}

	public Mono<AttributionResponse> execute(GetAttributionRequest request) {
		Mono<java.util.List<LedgerServicePort.TransactionData>> transactionsStream;
		if (request.memberId() != null) {
			transactionsStream = ledgerServicePort.findTransactionsByMemberId(request.groupId(), request.memberId()).collectList();
		} else {
			transactionsStream = ledgerServicePort.findTransactionsByGroupId(request.groupId()).collectList();
		}

		return transactionsStream
			.zipWith(identityServicePort.getMembersByGroupId(request.groupId())
				.collectMap(IdentityServicePort.MemberData::id))
			.map(tuple -> {
				var transactions = tuple.getT1();
				Map<UUID, IdentityServicePort.MemberData> memberMap = tuple.getT2();

				// Build memberNames map for passing to domain service (complete value objects)
				Map<UUID, String> memberNames = memberMap.entrySet()
					.stream()
					.collect(java.util.stream.Collectors.toMap(
						Map.Entry::getKey,
						entry -> entry.getValue().name()
					));

				var attribution = attributionService.computeAttribution(transactions, memberNames);

				var memberData = attribution.getMemberStats()
					.stream()
					.map(stats -> new AttributionResponse.MemberAttributionData(
						stats.getMemberId(),
						stats.getMemberName(),
						stats.getTotalContributions().getAmount(),
						stats.getTotalInterestEarned().getAmount(),
						stats.getTotalLoansRequested().getAmount(),
						stats.getTotalLoansDisbursed().getAmount(),
						stats.getTotalRepaid().getAmount(),
						stats.getTotalPenalties().getAmount(),
						stats.getNetPosition().getAmount()
					))
					.toList();

				return new AttributionResponse(memberData);
			});
	}
}
