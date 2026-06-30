package tz.co.kobatrust.analytics.api.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analytics.api.dto.request.*;
import tz.co.kobatrust.analytics.api.dto.response.*;
import tz.co.kobatrust.analytics.application.usecase.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

	private final GetLoanFunnelUseCase getLoanFunnelUseCase;
	private final GetArrearsUseCase getArrearsUseCase;
	private final GetAttributionUseCase getAttributionUseCase;
	private final GetShareOutProjectionUseCase getShareOutProjectionUseCase;
	private final ExportReportUseCase exportReportUseCase;

	public AnalyticsController(
		GetLoanFunnelUseCase getLoanFunnelUseCase,
		GetArrearsUseCase getArrearsUseCase,
		GetAttributionUseCase getAttributionUseCase,
		GetShareOutProjectionUseCase getShareOutProjectionUseCase,
		ExportReportUseCase exportReportUseCase
	) {
		this.getLoanFunnelUseCase = getLoanFunnelUseCase;
		this.getArrearsUseCase = getArrearsUseCase;
		this.getAttributionUseCase = getAttributionUseCase;
		this.getShareOutProjectionUseCase = getShareOutProjectionUseCase;
		this.exportReportUseCase = exportReportUseCase;
	}

	@GetMapping("/groups/{groupId}/funnel")
	public Mono<LoanFunnelResponse> getLoanFunnel(@PathVariable UUID groupId) {
		return getLoanFunnelUseCase.execute(new GetLoanFunnelRequest(groupId));
	}

	@GetMapping("/groups/{groupId}/arrears")
	public Mono<ArrearsResponse> getArrears(
		@PathVariable UUID groupId,
		@RequestParam(required = false) UUID memberId
	) {
		return getArrearsUseCase.execute(new GetArrearsRequest(groupId, memberId));
	}

	@GetMapping("/groups/{groupId}/attribution")
	public Mono<AttributionResponse> getAttribution(
		@PathVariable UUID groupId,
		@RequestParam(required = false) UUID memberId
	) {
		return getAttributionUseCase.execute(new GetAttributionRequest(groupId, memberId));
	}

	@GetMapping("/groups/{groupId}/projection")
	public Mono<ShareOutProjectionResponse> getShareOutProjection(
		@PathVariable UUID groupId,
		@RequestParam(required = false) UUID memberId
	) {
		return getShareOutProjectionUseCase.execute(new GetShareOutProjectionRequest(groupId, memberId));
	}

	@PostMapping(value = "/export", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
	public Mono<byte[]> exportReport(@RequestBody ExportReportRequest request) {
		return exportReportUseCase.execute(request);
	}
}
