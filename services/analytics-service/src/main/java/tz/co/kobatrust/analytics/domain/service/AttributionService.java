package tz.co.kobatrust.analytics.domain.service;

import org.springframework.stereotype.Service;
import tz.co.kobatrust.analytics.application.port.LedgerServicePort.TransactionData;
import tz.co.kobatrust.analytics.domain.value.AttributionStatement;
import tz.co.kobatrust.analytics.domain.value.MemberStats;
import tz.co.kobatrust.analytics.domain.value.Money;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AttributionService {

	public AttributionStatement computeAttribution(List<TransactionData> transactions, Map<UUID, String> memberNames) {
		Map<UUID, MemberStatsBuilder> statsMap = new HashMap<>();

		for (TransactionData transaction : transactions) {
			MemberStatsBuilder builder = statsMap.computeIfAbsent(
				transaction.memberId(),
				key -> new MemberStatsBuilder(transaction.memberId())
			);

			String type = transaction.type();
			BigDecimal amount = transaction.amount();

			if ("CONTRIBUTION".equals(type)) {
				builder.addContribution(amount);
			} else if ("LOAN_REQUEST".equals(type)) {
				builder.addLoanRequest(amount);
			} else if ("LOAN_DISBURSEMENT".equals(type)) {
				builder.addLoanDisbursement(amount);
			} else if ("LOAN_REPAYMENT".equals(type)) {
				builder.addRepayment(amount);
			} else if ("INTEREST_ACCRUAL".equals(type)) {
				builder.addInterest(amount);
			} else if ("PENALTY_ASSESSMENT".equals(type)) {
				builder.addPenalty(amount);
			}
		}

		List<MemberStats> memberStats = statsMap.values()
			.stream()
			.map(builder -> builder.build(memberNames))
			.collect(Collectors.toList());

		return AttributionStatement.of(memberStats);
	}

	private static class MemberStatsBuilder {
		private final UUID memberId;
		private BigDecimal totalContributions = BigDecimal.ZERO;
		private BigDecimal totalInterestEarned = BigDecimal.ZERO;
		private BigDecimal totalLoansRequested = BigDecimal.ZERO;
		private BigDecimal totalLoansDisbursed = BigDecimal.ZERO;
		private BigDecimal totalRepaid = BigDecimal.ZERO;
		private BigDecimal totalPenalties = BigDecimal.ZERO;

		MemberStatsBuilder(UUID memberId) {
			this.memberId = memberId;
		}

		void addContribution(BigDecimal amount) {
			this.totalContributions = this.totalContributions.add(amount);
		}

		void addLoanRequest(BigDecimal amount) {
			this.totalLoansRequested = this.totalLoansRequested.add(amount);
		}

		void addLoanDisbursement(BigDecimal amount) {
			this.totalLoansDisbursed = this.totalLoansDisbursed.add(amount);
		}

		void addRepayment(BigDecimal amount) {
			this.totalRepaid = this.totalRepaid.add(amount);
		}

		void addInterest(BigDecimal amount) {
			this.totalInterestEarned = this.totalInterestEarned.add(amount);
		}

		void addPenalty(BigDecimal amount) {
			this.totalPenalties = this.totalPenalties.add(amount);
		}

		MemberStats build(Map<UUID, String> memberNames) {
			String memberName = memberNames.getOrDefault(memberId, "");
			return MemberStats.of(
				memberId,
				memberName,
				Money.of(totalContributions),
				Money.of(totalInterestEarned),
				Money.of(totalLoansRequested),
				Money.of(totalLoansDisbursed),
				Money.of(totalRepaid),
				Money.of(totalPenalties)
			);
		}
	}
}
