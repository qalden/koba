package tz.co.kobatrust.analytics.application.port;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public interface LedgerServicePort {

	record TransactionData(
		UUID id,
		UUID memberId,
		UUID groupId,
		String type, // CONTRIBUTION, LOAN_DISBURSEMENT, LOAN_REPAYMENT, INTEREST_ACCRUAL, PENALTY_ASSESSMENT
		BigDecimal amount,
		LocalDate recordedDate
	) {}

	Flux<TransactionData> findTransactionsByGroupId(UUID groupId);

	Flux<TransactionData> findTransactionsByMemberId(UUID groupId, UUID memberId);

	Mono<BigDecimal> getGroupBalance(UUID groupId);
}
