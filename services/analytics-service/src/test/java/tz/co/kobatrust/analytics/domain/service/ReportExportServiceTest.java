package tz.co.kobatrust.analytics.domain.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analytics.api.dto.response.LoanFunnelResponse;
import tz.co.kobatrust.analytics.api.dto.response.ArrearsResponse;
import tz.co.kobatrust.analytics.api.dto.response.AttributionResponse;
import tz.co.kobatrust.analytics.api.dto.response.ShareOutProjectionResponse;
import tz.co.kobatrust.analytics.infrastructure.persistence.CSVExporter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ReportExportServiceTest {

	private ReportExportService service;
	private CSVExporter csvExporter;

	@BeforeEach
	void setUp() {
		csvExporter = new CSVExporter();
		service = new ReportExportService(csvExporter);
	}

	@Test
	public void exportLoanFunnelWithCsvFormat() {
		LoanFunnelResponse response = new LoanFunnelResponse(100, 80, 60,
			BigDecimal.valueOf(0.8), BigDecimal.valueOf(0.75), LocalDateTime.now());

		byte[] result = service.exportLoanFunnel(response, "CSV");

		assertNotNull(result);
		assertTrue(result.length > 0, "CSV export should produce non-empty bytes");
		String csv = new String(result);
		assertTrue(csv.contains("Requested Count"), "CSV should contain 'Requested Count'");
		assertTrue(csv.contains("100"), "CSV should contain requested count value");
	}

	@Test
	public void exportLoanFunnelWithPdfFormatReturnsCsv() {
		LoanFunnelResponse response = new LoanFunnelResponse(100, 80, 60,
			BigDecimal.valueOf(0.8), BigDecimal.valueOf(0.75), LocalDateTime.now());

		byte[] result = service.exportLoanFunnel(response, "PDF");

		assertNotNull(result);
		assertTrue(result.length > 0, "PDF export (currently CSV) should produce non-empty bytes");
	}

	@Test
	public void exportLoanFunnelWithInvalidFormatThrows() {
		LoanFunnelResponse response = new LoanFunnelResponse(100, 80, 60,
			BigDecimal.valueOf(0.8), BigDecimal.valueOf(0.75), LocalDateTime.now());

		assertThrows(IllegalArgumentException.class, () ->
			service.exportLoanFunnel(response, "INVALID")
		);
	}

	@Test
	public void exportArrearsWithCsvFormat() {
		ArrearsResponse response = new ArrearsResponse(
			List.of(),
			BigDecimal.ZERO
		);

		byte[] result = service.exportArrears(response, "CSV");

		assertNotNull(result);
		assertTrue(result.length > 0);
		String csv = new String(result);
		assertTrue(csv.contains("Member ID"), "CSV should contain header");
	}

	@Test
	public void exportAttributionWithCsvFormat() {
		AttributionResponse response = new AttributionResponse(List.of());

		byte[] result = service.exportAttribution(response, "CSV");

		assertNotNull(result);
		assertTrue(result.length > 0);
		String csv = new String(result);
		assertTrue(csv.contains("Member ID"), "CSV should contain header");
	}

	@Test
	public void exportShareOutWithCsvFormat() {
		ShareOutProjectionResponse response = new ShareOutProjectionResponse(
			BigDecimal.valueOf(10000),
			List.of()
		);

		byte[] result = service.exportShareOut(response, "CSV");

		assertNotNull(result);
		assertTrue(result.length > 0);
		String csv = new String(result);
		assertTrue(csv.contains("Member ID"), "CSV should contain header");
	}

	@Test
	public void exportReportAcceptsAllFormats() {
		String[] formats = {"CSV", "PDF", "csv", "pdf"};
		LoanFunnelResponse response = new LoanFunnelResponse(10, 8, 6,
			BigDecimal.valueOf(0.8), BigDecimal.valueOf(0.75), LocalDateTime.now());

		for (String format : formats) {
			byte[] result = service.exportLoanFunnel(response, format);
			assertNotNull(result);
			assertTrue(result.length > 0);
		}
	}
}
