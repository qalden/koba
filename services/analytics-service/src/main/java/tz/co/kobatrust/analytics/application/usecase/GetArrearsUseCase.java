package tz.co.kobatrust.analytics.application.usecase;

import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analytics.api.dto.request.GetArrearsRequest;
import tz.co.kobatrust.analytics.api.dto.response.ArrearsResponse;
import tz.co.kobatrust.analytics.application.port.LoanServicePort;
import tz.co.kobatrust.analytics.domain.service.ArrearsService;

import java.math.BigDecimal;

@Service
public class GetArrearsUseCase {

	private final LoanServicePort loanServicePort;
	private final ArrearsService arrearsService;

	public GetArrearsUseCase(LoanServicePort loanServicePort, ArrearsService arrearsService) {
		this.loanServicePort = loanServicePort;
		this.arrearsService = arrearsService;
	}

	public Mono<ArrearsResponse> execute(GetArrearsRequest request) {
		return loanServicePort.findLoansByGroupId(request.groupId())
			.collectList()
			.map(loans -> {
				var arrearsList = arrearsService.computeArrearsForGroup(loans);

				var memberArrearsData = arrearsList.stream()
					.map(a -> new ArrearsResponse.MemberArrearsData(
						a.getMemberId(),
						"", // Note: name comes from identity service in real impl
						a.getTotalOutstanding().getAmount(),
						a.getMemberArrearsCount(),
						a.getMaxDaysOverdue()
					))
					.toList();

				BigDecimal totalOutstanding = arrearsList.stream()
					.map(a -> a.getTotalOutstanding().getAmount())
					.reduce(BigDecimal.ZERO, BigDecimal::add);

				return new ArrearsResponse(memberArrearsData, totalOutstanding);
			});
	}
}
