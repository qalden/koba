package tz.co.kobatrust.analytics.application.usecase;

import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analytics.api.dto.request.GetAttributionRequest;
import tz.co.kobatrust.analytics.api.dto.response.AttributionResponse;
import tz.co.kobatrust.analytics.application.port.LedgerServicePort;
import tz.co.kobatrust.analytics.domain.service.AttributionService;

@Service
public class GetAttributionUseCase {

	private final LedgerServicePort ledgerServicePort;
	private final AttributionService attributionService;

	public GetAttributionUseCase(LedgerServicePort ledgerServicePort, AttributionService attributionService) {
		this.ledgerServicePort = ledgerServicePort;
		this.attributionService = attributionService;
	}

	public Mono<AttributionResponse> execute(GetAttributionRequest request) {
		return ledgerServicePort.findTransactionsByGroupId(request.groupId())
			.collectList()
			.map(transactions -> {
				var attribution = attributionService.computeAttribution(transactions);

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
