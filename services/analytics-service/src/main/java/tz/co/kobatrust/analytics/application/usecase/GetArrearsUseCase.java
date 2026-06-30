package tz.co.kobatrust.analytics.application.usecase;

import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analytics.api.dto.request.GetArrearsRequest;
import tz.co.kobatrust.analytics.api.dto.response.ArrearsResponse;
import tz.co.kobatrust.analytics.application.port.IdentityServicePort;
import tz.co.kobatrust.analytics.application.port.LoanServicePort;
import tz.co.kobatrust.analytics.domain.service.ArrearsService;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Service
public class GetArrearsUseCase {

	private final LoanServicePort loanServicePort;
	private final ArrearsService arrearsService;
	private final IdentityServicePort identityServicePort;

	public GetArrearsUseCase(
		LoanServicePort loanServicePort,
		ArrearsService arrearsService,
		IdentityServicePort identityServicePort
	) {
		this.loanServicePort = loanServicePort;
		this.arrearsService = arrearsService;
		this.identityServicePort = identityServicePort;
	}

	public Mono<ArrearsResponse> execute(GetArrearsRequest request) {
		Mono<java.util.List<LoanServicePort.LoanData>> loansStream;
		if (request.memberId() != null) {
			// Member-scoped query: must post-filter by groupId since port has no group-scoped method
			loansStream = loanServicePort.findLoansByBorrowerId(request.memberId())
				.filter(l -> request.groupId().equals(l.groupId()))
				.collectList();
		} else {
			loansStream = loanServicePort.findLoansByGroupId(request.groupId()).collectList();
		}

		return loansStream
			.zipWith(identityServicePort.getMembersByGroupId(request.groupId())
				.collectMap(IdentityServicePort.MemberData::id))
			.map(tuple -> {
				var loans = tuple.getT1();
				Map<UUID, IdentityServicePort.MemberData> memberMap = tuple.getT2();

				var arrearsList = arrearsService.computeArrearsForGroup(loans);

				var memberArrearsData = arrearsList.stream()
					.map(a -> {
						String memberName = memberMap.containsKey(a.getMemberId())
							? memberMap.get(a.getMemberId()).name()
							: "Unknown";
						return new ArrearsResponse.MemberArrearsData(
							a.getMemberId(),
							memberName,
							a.getTotalOutstanding().getAmount(),
							a.getMemberArrearsCount(),
							a.getMaxDaysOverdue()
						);
					})
					.toList();

				BigDecimal totalOutstanding = arrearsList.stream()
					.map(a -> a.getTotalOutstanding().getAmount())
					.reduce(BigDecimal.ZERO, BigDecimal::add);

				return new ArrearsResponse(memberArrearsData, totalOutstanding);
			});
	}
}
