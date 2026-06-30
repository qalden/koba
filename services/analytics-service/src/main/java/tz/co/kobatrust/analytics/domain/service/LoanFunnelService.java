package tz.co.kobatrust.analytics.domain.service;

import org.springframework.stereotype.Service;
import tz.co.kobatrust.analytics.application.port.LoanServicePort.LoanData;
import tz.co.kobatrust.analytics.domain.value.LoanFunnel;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class LoanFunnelService {

	public LoanFunnel computeFunnel(List<LoanData> loans) {
		long requestedCount = loans.size();
		long approvedCount = loans.stream()
			.filter(loan -> loan.status().equals("ACTIVE") || loan.status().equals("OVERDUE") || loan.status().equals("SETTLED"))
			.count();
		long disbursedCount = loans.stream()
			.filter(loan -> loan.disbursementDate() != null)
			.count();

		return LoanFunnel.of(
			(int) requestedCount,
			(int) approvedCount,
			(int) disbursedCount,
			LocalDateTime.now()
		);
	}
}
