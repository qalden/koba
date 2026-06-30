package tz.co.kobatrust.analytics.application.usecase;

import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analytics.api.dto.request.GetLoanFunnelRequest;
import tz.co.kobatrust.analytics.api.dto.response.LoanFunnelResponse;
import tz.co.kobatrust.analytics.application.port.LoanServicePort;
import tz.co.kobatrust.analytics.domain.service.LoanFunnelService;

import java.time.LocalDateTime;

@Service
public class GetLoanFunnelUseCase {

	private final LoanServicePort loanServicePort;
	private final LoanFunnelService loanFunnelService;

	public GetLoanFunnelUseCase(LoanServicePort loanServicePort, LoanFunnelService loanFunnelService) {
		this.loanServicePort = loanServicePort;
		this.loanFunnelService = loanFunnelService;
	}

	public Mono<LoanFunnelResponse> execute(GetLoanFunnelRequest request) {
		return loanServicePort.findLoansByGroupId(request.groupId())
			.collectList()
			.map(loans -> {
				var funnel = loanFunnelService.computeFunnel(loans);
				return new LoanFunnelResponse(
					funnel.getRequestedCount(),
					funnel.getApprovedCount(),
					funnel.getDisbursedCount(),
					funnel.getApprovalRate(),
					funnel.getDisbursementRate(),
					LocalDateTime.now()
				);
			});
	}
}
