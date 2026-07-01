package tz.co.kobatrust.analytics.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
	@Operation(
		summary = "Get loan funnel metrics",
		description = "Requested vs approved vs disbursed loans for a group"
	)
	@ApiResponse(responseCode = "200", description = "Funnel data retrieved successfully")
	@ApiResponse(responseCode = "404", description = "Group not found")
	public Mono<LoanFunnelResponse> getLoanFunnel(
		@PathVariable UUID groupId
	) {
		return getLoanFunnelUseCase.execute(new GetLoanFunnelRequest(groupId));
	}

	@GetMapping("/groups/{groupId}/arrears")
	@Operation(
		summary = "Get arrears for group or member",
		description = "Overdue loans and outstanding amounts by member"
	)
	@ApiResponse(responseCode = "200", description = "Arrears data retrieved successfully")
	@ApiResponse(responseCode = "404", description = "Group not found")
	public Mono<ArrearsResponse> getArrears(
		@PathVariable UUID groupId,
		@RequestParam(required = false)
		@Parameter(description = "Filter to specific member (optional)")
		UUID memberId
	) {
		return getArrearsUseCase.execute(new GetArrearsRequest(groupId, memberId));
	}

	@GetMapping("/groups/{groupId}/attribution")
	@Operation(
		summary = "Get member attribution",
		description = "Per-member contributions, loans, interest, and penalties"
	)
	@ApiResponse(responseCode = "200", description = "Attribution statement retrieved successfully")
	@ApiResponse(responseCode = "404", description = "Group not found")
	public Mono<AttributionResponse> getAttribution(
		@PathVariable UUID groupId,
		@RequestParam(required = false)
		@Parameter(description = "Filter to specific member (optional)")
		UUID memberId
	) {
		return getAttributionUseCase.execute(new GetAttributionRequest(groupId, memberId));
	}

	@GetMapping("/groups/{groupId}/projection")
	@Operation(
		summary = "Get share-out projections",
		description = "Projected share amounts for each member based on current pool and contributions"
	)
	@ApiResponse(responseCode = "200", description = "Projections retrieved successfully")
	@ApiResponse(responseCode = "404", description = "Group not found")
	public Mono<ShareOutProjectionResponse> getShareOutProjection(
		@PathVariable UUID groupId,
		@RequestParam(required = false)
		@Parameter(description = "Filter to specific member (optional)")
		UUID memberId
	) {
		return getShareOutProjectionUseCase.execute(new GetShareOutProjectionRequest(groupId, memberId));
	}

	@PostMapping(value = "/export", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
	@Operation(
		summary = "Export report",
		description = "Export analytics report as CSV or PDF file"
	)
	@ApiResponse(
		responseCode = "200",
		description = "Report file generated successfully",
		content = @Content(mediaType = "application/octet-stream")
	)
	@ApiResponse(responseCode = "400", description = "Invalid export request or unsupported format")
	@ApiResponse(responseCode = "404", description = "Group not found")
	public Mono<ResponseEntity<byte[]>> exportReport(@RequestBody ExportReportRequest request) {
		return exportReportUseCase.execute(request)
			.map(bytes -> ResponseEntity.ok()
				.header(HttpHeaders.CONTENT_DISPOSITION,
					"attachment; filename=\"report-" + request.reportType().toLowerCase() + ".csv\"")
				.header(HttpHeaders.CONTENT_TYPE, "text/csv; charset=utf-8")
				.body(bytes));
	}
}
