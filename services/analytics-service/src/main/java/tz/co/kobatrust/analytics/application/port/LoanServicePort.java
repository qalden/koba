package tz.co.kobatrust.analytics.application.port;

import reactor.core.publisher.Flux;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public interface LoanServicePort {

	record LoanData(
		UUID id,
		UUID borrowerId,
		UUID groupId,
		BigDecimal principal,
		String status, // ACTIVE, OVERDUE, SETTLED
		LocalDate disbursementDate,
		LocalDate endDate,
		BigDecimal totalInterestDue,
		BigDecimal totalPenaltiesDue
	) {}

	Flux<LoanData> findLoansByGroupId(UUID groupId);

	Flux<LoanData> findLoansByBorrowerId(UUID borrowerId);

	Flux<LoanData> findLoansByStatus(String status);
}
