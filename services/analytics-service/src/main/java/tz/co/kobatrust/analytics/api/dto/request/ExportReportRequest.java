package tz.co.kobatrust.analytics.api.dto.request;

import java.util.UUID;

public record ExportReportRequest(
	UUID groupId,
	String reportType, // FUNNEL, ARREARS, ATTRIBUTION, SHAREOUT
	String format // CSV, PDF
) {}
