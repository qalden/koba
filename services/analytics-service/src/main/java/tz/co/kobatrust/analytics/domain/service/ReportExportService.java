package tz.co.kobatrust.analytics.domain.service;

import org.springframework.stereotype.Service;
import tz.co.kobatrust.analytics.api.dto.response.LoanFunnelResponse;
import tz.co.kobatrust.analytics.api.dto.response.ArrearsResponse;
import tz.co.kobatrust.analytics.api.dto.response.AttributionResponse;
import tz.co.kobatrust.analytics.api.dto.response.ShareOutProjectionResponse;
import tz.co.kobatrust.analytics.infrastructure.persistence.CSVExporter;

@Service
public class ReportExportService {

	private final CSVExporter csvExporter;

	public ReportExportService(CSVExporter csvExporter) {
		this.csvExporter = csvExporter;
	}

	public byte[] exportLoanFunnel(LoanFunnelResponse response, String format) {
		if ("csv".equalsIgnoreCase(format)) {
			return csvExporter.toCSV(response);
		} else if ("pdf".equalsIgnoreCase(format)) {
			// PDF export to be implemented in later phase
			return csvExporter.toCSV(response);
		} else {
			throw new IllegalArgumentException("Unsupported format: " + format);
		}
	}

	public byte[] exportArrears(ArrearsResponse response, String format) {
		if ("csv".equalsIgnoreCase(format)) {
			return csvExporter.toCSV(response);
		} else if ("pdf".equalsIgnoreCase(format)) {
			// PDF export to be implemented in later phase
			return csvExporter.toCSV(response);
		} else {
			throw new IllegalArgumentException("Unsupported format: " + format);
		}
	}

	public byte[] exportAttribution(AttributionResponse response, String format) {
		if ("csv".equalsIgnoreCase(format)) {
			return csvExporter.toCSV(response);
		} else if ("pdf".equalsIgnoreCase(format)) {
			// PDF export to be implemented in later phase
			return csvExporter.toCSV(response);
		} else {
			throw new IllegalArgumentException("Unsupported format: " + format);
		}
	}

	public byte[] exportShareOut(ShareOutProjectionResponse response, String format) {
		if ("csv".equalsIgnoreCase(format)) {
			return csvExporter.toCSV(response);
		} else if ("pdf".equalsIgnoreCase(format)) {
			// PDF export to be implemented in later phase
			return csvExporter.toCSV(response);
		} else {
			throw new IllegalArgumentException("Unsupported format: " + format);
		}
	}
}
