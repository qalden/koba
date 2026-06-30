package tz.co.kobatrust.analytics.application.usecase;

import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analytics.api.dto.request.ExportReportRequest;
import tz.co.kobatrust.analytics.domain.service.ReportExportService;

@Service
public class ExportReportUseCase {

	private final ReportExportService reportExportService;

	public ExportReportUseCase(ReportExportService reportExportService) {
		this.reportExportService = reportExportService;
	}

	public Mono<byte[]> execute(ExportReportRequest request) {
		return Mono.fromCallable(() -> reportExportService.exportReport(request.groupId(), request.reportType(), request.format()));
	}
}
