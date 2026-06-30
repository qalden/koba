package tz.co.kobatrust.analytics.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analytics.api.dto.request.*;
import tz.co.kobatrust.analytics.api.dto.response.*;
import tz.co.kobatrust.analytics.application.usecase.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/analytics")
@Tag(name = "Analytics", description = "Loan funnels, arrears, attribution, and share-out analytics")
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
	@Operation(summary = "Get loan funnel metrics", description = "Requested vs approved vs disbursed loans")
	@ApiResponse(responseCode = "200", description = "Funnel data")
	@ApiResponse(responseCode = "404", description = "Group not found")
	public Mono<LoanFunnelResponse> getLoanFunnel(@PathVariable UUID groupId) {
		return getLoanFunnelUseCase.execute(new GetLoanFunnelRequest(groupId));
	}

	@GetMapping("/groups/{groupId}/arrears")
	@Operation(summary = "Get arrears for group or member", description = "Overdue loans and outstanding amounts")
	@ApiResponse(responseCode = "200", description = "Arrears data")
	@ApiResponse(responseCode = "404", description = "Group not found")
	public Mono<ArrearsResponse> getArrears(
		@PathVariable UUID groupId,
		@RequestParam(required = false) UUID memberId
	) {
		return getArrearsUseCase.execute(new GetArrearsRequest(groupId, memberId));
	}

	@GetMapping("/groups/{groupId}/attribution")
	@Operation(summary = "Get member attribution", description = "Per-member contributions, loans, interest, penalties")
	@ApiResponse(responseCode = "200", description = "Attribution statement")
	@ApiResponse(responseCode = "404", description = "Group not found")
	public Mono<AttributionResponse> getAttribution(
		@PathVariable UUID groupId,
		@RequestParam(required = false) UUID memberId
	) {
		return getAttributionUseCase.execute(new GetAttributionRequest(groupId, memberId));
	}

	@GetMapping("/groups/{groupId}/projection")
	@Operation(summary = "Get share-out projections", description = "Projected share amounts for each member")
	@ApiResponse(responseCode = "200", description = "Projections")
	@ApiResponse(responseCode = "404", description = "Group not found")
	public Mono<ShareOutProjectionResponse> getShareOutProjection(
		@PathVariable UUID groupId,
		@RequestParam(required = false) UUID memberId
	) {
		return getShareOutProjectionUseCase.execute(new GetShareOutProjectionRequest(groupId, memberId));
	}

	@PostMapping(value = "/export", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
	@Operation(summary = "Export report", description = "Export analytics as CSV or PDF")
	@ApiResponse(responseCode = "200", description = "Report file", content = @Content(mediaType = "application/octet-stream"))
	@ApiResponse(responseCode = "400", description = "Invalid export request")
	public Mono<byte[]> exportReport(@RequestBody ExportReportRequest request) {
		return exportReportUseCase.execute(request);
	}
}
