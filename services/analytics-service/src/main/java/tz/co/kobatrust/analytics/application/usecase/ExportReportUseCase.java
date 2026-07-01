package tz.co.kobatrust.analytics.application.usecase;

import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analytics.api.dto.request.ExportReportRequest;
import tz.co.kobatrust.analytics.api.dto.request.GetLoanFunnelRequest;
import tz.co.kobatrust.analytics.api.dto.request.GetArrearsRequest;
import tz.co.kobatrust.analytics.api.dto.request.GetAttributionRequest;
import tz.co.kobatrust.analytics.api.dto.request.GetShareOutProjectionRequest;
import tz.co.kobatrust.analytics.domain.service.ReportExportService;

import java.util.UUID;

@Service
public class ExportReportUseCase {

	private final GetLoanFunnelUseCase getLoanFunnelUseCase;
	private final GetArrearsUseCase getArrearsUseCase;
	private final GetAttributionUseCase getAttributionUseCase;
	private final GetShareOutProjectionUseCase getShareOutProjectionUseCase;
	private final ReportExportService reportExportService;

	public ExportReportUseCase(
		GetLoanFunnelUseCase getLoanFunnelUseCase,
		GetArrearsUseCase getArrearsUseCase,
		GetAttributionUseCase getAttributionUseCase,
		GetShareOutProjectionUseCase getShareOutProjectionUseCase,
		ReportExportService reportExportService
	) {
		this.getLoanFunnelUseCase = getLoanFunnelUseCase;
		this.getArrearsUseCase = getArrearsUseCase;
		this.getAttributionUseCase = getAttributionUseCase;
		this.getShareOutProjectionUseCase = getShareOutProjectionUseCase;
		this.reportExportService = reportExportService;
	}

	public Mono<byte[]> execute(ExportReportRequest request) {
		UUID groupId = request.groupId();
		String reportType = request.reportType().toUpperCase();
		String format = request.format().toLowerCase();

		return switch (reportType) {
			case "FUNNEL" -> getLoanFunnelUseCase.execute(new GetLoanFunnelRequest(groupId))
				.map(response -> reportExportService.exportLoanFunnel(response, format));
			case "ARREARS" -> getArrearsUseCase.execute(new GetArrearsRequest(groupId, null))
				.map(response -> reportExportService.exportArrears(response, format));
			case "ATTRIBUTION" -> getAttributionUseCase.execute(new GetAttributionRequest(groupId, null))
				.map(response -> reportExportService.exportAttribution(response, format));
			case "SHAREOUT" -> getShareOutProjectionUseCase.execute(new GetShareOutProjectionRequest(groupId, null))
				.map(response -> reportExportService.exportShareOut(response, format));
			default -> Mono.error(new IllegalArgumentException("Unsupported report type: " + reportType));
		};
	}
}
