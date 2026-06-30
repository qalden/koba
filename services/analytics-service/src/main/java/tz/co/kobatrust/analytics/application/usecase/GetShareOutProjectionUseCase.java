package tz.co.kobatrust.analytics.application.usecase;

import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analytics.api.dto.request.GetShareOutProjectionRequest;
import tz.co.kobatrust.analytics.api.dto.response.ShareOutProjectionResponse;
import tz.co.kobatrust.analytics.application.port.IdentityServicePort;
import tz.co.kobatrust.analytics.application.port.LedgerServicePort;
import tz.co.kobatrust.analytics.domain.service.ShareOutProjectionService;
import tz.co.kobatrust.analytics.domain.value.Money;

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
		// Always compute projections with full group data for correct math, then filter output if needed
		return ledgerServicePort.getGroupBalance(request.groupId())
			.zipWith(ledgerServicePort.findTransactionsByGroupId(request.groupId()).collectList())
			.zipWith(identityServicePort.getMembersByGroupId(request.groupId())
				.collectMap(IdentityServicePort.MemberData::id))
			.map(tuple -> {
				BigDecimal currentBalance = tuple.getT1().getT1();
				var allTransactions = tuple.getT1().getT2();
				Map<UUID, IdentityServicePort.MemberData> memberMap = tuple.getT2();

				// Compute projections with all group transactions
				var allProjections = shareOutProjectionService.computeProjections(
					request.groupId(),
					allTransactions,
					Money.of(currentBalance)
				);

				// Filter to requested member if specified
				if (request.memberId() != null) {
					final UUID mid = request.memberId();
					allProjections = allProjections.stream()
						.filter(p -> p.getMemberId().equals(mid))
						.toList();
				}

				var projectionData = allProjections.stream()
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
