package tz.co.kobatrust.analytics.application.usecase;

import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analytics.api.dto.request.GetShareOutProjectionRequest;
import tz.co.kobatrust.analytics.api.dto.response.ShareOutProjectionResponse;
import tz.co.kobatrust.analytics.application.port.IdentityServicePort;
import tz.co.kobatrust.analytics.application.port.LedgerServicePort;
import tz.co.kobatrust.analytics.domain.service.ShareOutProjectionService;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Service
public class GetShareOutProjectionUseCase {

	private final LedgerServicePort ledgerServicePort;
	private final ShareOutProjectionService shareOutProjectionService;
	private final IdentityServicePort identityServicePort;

	public GetShareOutProjectionUseCase(
		LedgerServicePort ledgerServicePort,
		ShareOutProjectionService shareOutProjectionService,
		IdentityServicePort identityServicePort
	) {
		this.ledgerServicePort = ledgerServicePort;
		this.shareOutProjectionService = shareOutProjectionService;
		this.identityServicePort = identityServicePort;
	}

	public Mono<ShareOutProjectionResponse> execute(GetShareOutProjectionRequest request) {
		Mono<java.util.List<LedgerServicePort.TransactionData>> transactionsStream;
		if (request.memberId() != null) {
			transactionsStream = ledgerServicePort.findTransactionsByMemberId(request.groupId(), request.memberId()).collectList();
		} else {
			transactionsStream = ledgerServicePort.findTransactionsByGroupId(request.groupId()).collectList();
		}

		return ledgerServicePort.getGroupBalance(request.groupId())
			.zipWith(transactionsStream)
			.zipWith(identityServicePort.getMembersByGroupId(request.groupId())
				.collectMap(IdentityServicePort.MemberData::id))
			.map(tuple -> {
				BigDecimal currentBalance = tuple.getT1().getT1();
				var transactions = tuple.getT1().getT2();
				Map<UUID, IdentityServicePort.MemberData> memberMap = tuple.getT2();

				var projections = shareOutProjectionService.computeProjections(currentBalance, transactions);

				var projectionData = projections.stream()
					.map(p -> {
						String memberName = memberMap.containsKey(p.getMemberId())
							? memberMap.get(p.getMemberId()).name()
							: "Unknown";
						return new ShareOutProjectionResponse.ProjectedShareOutData(
							p.getMemberId(),
							memberName,
							p.getExpectedFutureContributions().getAmount(),
							p.getProjectedShareOutAmount().getAmount()
						);
					})
					.toList();

				return new ShareOutProjectionResponse(currentBalance, projectionData);
			});
	}
}
