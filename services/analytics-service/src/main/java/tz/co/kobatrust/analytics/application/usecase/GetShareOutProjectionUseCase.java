package tz.co.kobatrust.analytics.application.usecase;

import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analytics.api.dto.request.GetShareOutProjectionRequest;
import tz.co.kobatrust.analytics.api.dto.response.ShareOutProjectionResponse;
import tz.co.kobatrust.analytics.application.port.LedgerServicePort;
import tz.co.kobatrust.analytics.domain.service.ShareOutProjectionService;

import java.math.BigDecimal;

@Service
public class GetShareOutProjectionUseCase {

	private final LedgerServicePort ledgerServicePort;
	private final ShareOutProjectionService shareOutProjectionService;

	public GetShareOutProjectionUseCase(LedgerServicePort ledgerServicePort, ShareOutProjectionService shareOutProjectionService) {
		this.ledgerServicePort = ledgerServicePort;
		this.shareOutProjectionService = shareOutProjectionService;
	}

	public Mono<ShareOutProjectionResponse> execute(GetShareOutProjectionRequest request) {
		return ledgerServicePort.getGroupBalance(request.groupId())
			.zipWith(ledgerServicePort.findTransactionsByGroupId(request.groupId()).collectList())
			.map(tuple -> {
				BigDecimal currentBalance = tuple.getT1();
				var transactions = tuple.getT2();

				var projections = shareOutProjectionService.computeProjections(currentBalance, transactions);

				var projectionData = projections.stream()
					.map(p -> new ShareOutProjectionResponse.ProjectedShareOutData(
						p.getMemberId(),
						p.getMemberName(),
						p.getExpectedFutureContributions().getAmount(),
						p.getProjectedShareOutAmount().getAmount()
					))
					.toList();

				return new ShareOutProjectionResponse(currentBalance, projectionData);
			});
	}
}
