package tz.co.kobatrust.analytics.infrastructure.persistence;

import org.springframework.stereotype.Component;
import tz.co.kobatrust.analytics.api.dto.response.LoanFunnelResponse;
import tz.co.kobatrust.analytics.api.dto.response.ArrearsResponse;
import tz.co.kobatrust.analytics.api.dto.response.AttributionResponse;
import tz.co.kobatrust.analytics.api.dto.response.ShareOutProjectionResponse;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;

@Component
public class CSVExporter {

	private static final String CRLF = "\r\n";
	private static final String COMMA = ",";
	private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

	public byte[] toCSV(LoanFunnelResponse response) {
		StringBuilder csv = new StringBuilder();

		// Headers
		csv.append("Metric").append(COMMA).append("Value").append(CRLF);

		// Data
		csv.append("Requested Count").append(COMMA).append(response.requestedCount()).append(CRLF);
		csv.append("Approved Count").append(COMMA).append(response.approvedCount()).append(CRLF);
		csv.append("Disbursed Count").append(COMMA).append(response.disbursedCount()).append(CRLF);
		csv.append("Approval Rate").append(COMMA).append(response.approvalRate()).append(CRLF);
		csv.append("Disbursement Rate").append(COMMA).append(response.disbursementRate()).append(CRLF);
		csv.append("As Of").append(COMMA).append(response.asOf().format(DATE_TIME_FORMATTER)).append(CRLF);

		return csv.toString().getBytes(StandardCharsets.UTF_8);
	}

	public byte[] toCSV(ArrearsResponse response) {
		StringBuilder csv = new StringBuilder();

		// Headers
		csv.append("Member ID").append(COMMA).append("Member Name").append(COMMA)
		   .append("Total Outstanding").append(COMMA).append("Arrears Count").append(COMMA)
		   .append("Max Days Overdue").append(CRLF);

		// Data rows
		for (ArrearsResponse.MemberArrearsData data : response.memberArrears()) {
			csv.append(escapeCSV(data.memberId().toString())).append(COMMA)
			   .append(escapeCSV(data.memberName())).append(COMMA)
			   .append(data.totalOutstanding()).append(COMMA)
			   .append(data.arrearsCount()).append(COMMA)
			   .append(data.maxDaysOverdue()).append(CRLF);
		}

		// Summary row
		csv.append("Total Outstanding").append(COMMA).append("").append(COMMA)
		   .append(response.totalOutstandingAcrossGroup()).append(CRLF);

		return csv.toString().getBytes(StandardCharsets.UTF_8);
	}

	public byte[] toCSV(AttributionResponse response) {
		StringBuilder csv = new StringBuilder();

		// Headers
		csv.append("Member ID").append(COMMA).append("Member Name").append(COMMA)
		   .append("Total Contributions").append(COMMA).append("Total Interest Earned").append(COMMA)
		   .append("Total Loans Requested").append(COMMA).append("Total Loans Disbursed").append(COMMA)
		   .append("Total Repaid").append(COMMA).append("Total Penalties").append(COMMA)
		   .append("Net Position").append(CRLF);

		// Data rows
		for (AttributionResponse.MemberAttributionData data : response.memberAttribution()) {
			csv.append(escapeCSV(data.memberId().toString())).append(COMMA)
			   .append(escapeCSV(data.memberName())).append(COMMA)
			   .append(data.totalContributions()).append(COMMA)
			   .append(data.totalInterestEarned()).append(COMMA)
			   .append(data.totalLoansRequested()).append(COMMA)
			   .append(data.totalLoansDisbursed()).append(COMMA)
			   .append(data.totalRepaid()).append(COMMA)
			   .append(data.totalPenalties()).append(COMMA)
			   .append(data.netPosition()).append(CRLF);
		}

		return csv.toString().getBytes(StandardCharsets.UTF_8);
	}

	public byte[] toCSV(ShareOutProjectionResponse response) {
		StringBuilder csv = new StringBuilder();

		// Headers
		csv.append("Member ID").append(COMMA).append("Member Name").append(COMMA)
		   .append("Expected Future Contributions").append(COMMA).append("Projected Share Out Amount").append(CRLF);

		// Data rows
		for (ShareOutProjectionResponse.ProjectedShareOutData data : response.projections()) {
			csv.append(escapeCSV(data.memberId().toString())).append(COMMA)
			   .append(escapeCSV(data.memberName())).append(COMMA)
			   .append(data.expectedFutureContributions()).append(COMMA)
			   .append(data.projectedShareOutAmount()).append(CRLF);
		}

		// Summary row
		csv.append("Current Pool Balance").append(COMMA).append("").append(COMMA)
		   .append("").append(COMMA).append(response.currentPoolBalance()).append(CRLF);

		return csv.toString().getBytes(StandardCharsets.UTF_8);
	}

	private String escapeCSV(String value) {
		if (value == null) {
			return "";
		}
		if (value.contains(COMMA) || value.contains("\"") || value.contains("\n")) {
			return "\"" + value.replace("\"", "\"\"") + "\"";
		}
		return value;
	}
}
