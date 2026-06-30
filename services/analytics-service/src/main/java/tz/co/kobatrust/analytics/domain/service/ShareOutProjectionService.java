package tz.co.kobatrust.analytics.domain.service;

import org.springframework.stereotype.Service;
import tz.co.kobatrust.analytics.application.port.LedgerServicePort.TransactionData;
import tz.co.kobatrust.analytics.domain.value.Money;
import tz.co.kobatrust.analytics.domain.value.ShareOutProjection;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ShareOutProjectionService {

	public List<ShareOutProjection> computeProjections(UUID groupId, List<TransactionData> transactions, Money currentPoolBalance) {
		Objects.requireNonNull(groupId, "groupId cannot be null");
		Objects.requireNonNull(transactions, "transactions cannot be null");
		Objects.requireNonNull(currentPoolBalance, "currentPoolBalance cannot be null");

		Map<UUID, ProjectionBuilder> projectionMap = new HashMap<>();

		for (TransactionData transaction : transactions) {
			ProjectionBuilder builder = projectionMap.computeIfAbsent(
				transaction.memberId(),
				key -> new ProjectionBuilder(transaction.memberId())
			);

			if ("CONTRIBUTION".equals(transaction.type())) {
				builder.addContribution(transaction.amount());
			}
		}

		// Calculate projected share out based on member contributions
		BigDecimal totalGroupContributions = projectionMap.values()
			.stream()
			.map(ProjectionBuilder::getTotalContributions)
			.reduce(BigDecimal.ZERO, BigDecimal::add);

		return projectionMap.values()
			.stream()
			.map(builder -> builder.build(currentPoolBalance.getAmount(), totalGroupContributions))
			.collect(Collectors.toList());
	}

	private static class ProjectionBuilder {
		private final UUID memberId;
		private BigDecimal totalContributions = BigDecimal.ZERO;

		ProjectionBuilder(UUID memberId) {
			this.memberId = memberId;
		}

		void addContribution(BigDecimal amount) {
			this.totalContributions = this.totalContributions.add(amount);
		}

		BigDecimal getTotalContributions() {
			return totalContributions;
		}

		ShareOutProjection build(BigDecimal currentPoolBalance, BigDecimal totalGroupContributions) {
			BigDecimal memberShare = BigDecimal.ZERO;
			if (totalGroupContributions.compareTo(BigDecimal.ZERO) > 0) {
				memberShare = currentPoolBalance
					.multiply(totalContributions)
					.divide(totalGroupContributions, 2, java.math.RoundingMode.HALF_UP);
			}

			return ShareOutProjection.of(
				memberId,
				Money.of(currentPoolBalance),
				Money.of(totalContributions),
				Money.of(memberShare)
			);
		}
	}
}
