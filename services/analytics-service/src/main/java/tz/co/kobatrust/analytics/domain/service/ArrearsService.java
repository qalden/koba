package tz.co.kobatrust.analytics.domain.service;

import org.springframework.stereotype.Service;
import tz.co.kobatrust.analytics.application.port.LoanServicePort.LoanData;
import tz.co.kobatrust.analytics.domain.value.Arrears;
import tz.co.kobatrust.analytics.domain.value.Money;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ArrearsService {

	public List<Arrears> computeArrearsForGroup(List<LoanData> loans) {
		LocalDate today = LocalDate.now();

		return loans.stream()
			.filter(loan -> "OVERDUE".equals(loan.status()))
			.collect(Collectors.groupingBy(LoanData::borrowerId))
			.entrySet()
			.stream()
			.map(entry -> {
				UUID memberId = entry.getKey();
				List<LoanData> memberLoans = entry.getValue();

				BigDecimal totalOutstanding = memberLoans.stream()
					.map(loan -> loan.principal()
						.add(loan.totalInterestDue())
						.add(loan.totalPenaltiesDue()))
					.reduce(BigDecimal.ZERO, BigDecimal::add);

				int arrearsCount = (int) memberLoans.size();

				int maxDaysOverdue = memberLoans.stream()
					.map(loan -> (int) java.time.temporal.ChronoUnit.DAYS.between(loan.endDate(), today))
					.max(Integer::compareTo)
					.orElse(0);

				return Arrears.of(memberId, Money.of(totalOutstanding), arrearsCount, maxDaysOverdue);
			})
			.collect(Collectors.toList());
	}
}
