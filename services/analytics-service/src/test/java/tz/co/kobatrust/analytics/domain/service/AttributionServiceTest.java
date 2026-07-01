package tz.co.kobatrust.analytics.domain.service;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analytics.application.port.LedgerServicePort;
import tz.co.kobatrust.analytics.domain.value.AttributionStatement;
import tz.co.kobatrust.analytics.domain.value.MemberStats;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class AttributionServiceTest {

	private final AttributionService service = new AttributionService();

	@Test
	public void computeAttributionWithSingleMember() {
		UUID groupId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();

		List<LedgerServicePort.TransactionData> transactions = Arrays.asList(
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId, groupId, "CONTRIBUTION", BigDecimal.valueOf(10000), LocalDate.now()
			),
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId, groupId, "LOAN_DISBURSEMENT", BigDecimal.valueOf(5000), LocalDate.now()
			),
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId, groupId, "LOAN_REPAYMENT", BigDecimal.valueOf(2000), LocalDate.now()
			),
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId, groupId, "INTEREST_ACCRUAL", BigDecimal.valueOf(500), LocalDate.now()
			)
		);

  Map<UUID, String> memberNames = new HashMap<>();
		AttributionStatement statement = service.computeAttribution(transactions, memberNames);

		assertEquals(1, statement.getMemberStats().size());
		MemberStats stats = statement.getMemberStats().get(0);
		assertEquals(memberId, stats.getMemberId());
		assertEquals(BigDecimal.valueOf(10000), stats.getTotalContributions().getAmount());
		assertEquals(BigDecimal.valueOf(500), stats.getTotalInterestEarned().getAmount());
		assertEquals(BigDecimal.valueOf(5000), stats.getTotalLoansDisbursed().getAmount());
		assertEquals(BigDecimal.valueOf(2000), stats.getTotalRepaid().getAmount());
	}

	@Test
	public void computeAttributionWithMultipleTransactionTypes() {
		UUID groupId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();

		List<LedgerServicePort.TransactionData> transactions = Arrays.asList(
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId, groupId, "CONTRIBUTION", BigDecimal.valueOf(6000), LocalDate.now()
			),
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId, groupId, "CONTRIBUTION", BigDecimal.valueOf(4000), LocalDate.now()
			),
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId, groupId, "LOAN_REQUEST", BigDecimal.valueOf(8000), LocalDate.now()
			),
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId, groupId, "INTEREST_ACCRUAL", BigDecimal.valueOf(200), LocalDate.now()
			),
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId, groupId, "PENALTY_ASSESSMENT", BigDecimal.valueOf(100), LocalDate.now()
			)
		);


  Map<UUID, String> memberNames = new HashMap<>();
		AttributionStatement statement = service.computeAttribution(transactions, memberNames);

		assertEquals(1, statement.getMemberStats().size());
		MemberStats stats = statement.getMemberStats().get(0);
		assertEquals(BigDecimal.valueOf(10000), stats.getTotalContributions().getAmount()); // 6000 + 4000
		assertEquals(BigDecimal.valueOf(8000), stats.getTotalLoansRequested().getAmount());
		assertEquals(BigDecimal.valueOf(200), stats.getTotalInterestEarned().getAmount());
		assertEquals(BigDecimal.valueOf(100), stats.getTotalPenalties().getAmount());
	}

	@Test
	public void computeAttributionWithMultipleMembers() {
		UUID groupId = UUID.randomUUID();
		UUID memberId1 = UUID.randomUUID();
		UUID memberId2 = UUID.randomUUID();

		List<LedgerServicePort.TransactionData> transactions = Arrays.asList(
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId1, groupId, "CONTRIBUTION", BigDecimal.valueOf(10000), LocalDate.now()
			),
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId1, groupId, "LOAN_DISBURSEMENT", BigDecimal.valueOf(5000), LocalDate.now()
			),
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId2, groupId, "CONTRIBUTION", BigDecimal.valueOf(8000), LocalDate.now()
			),
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId2, groupId, "INTEREST_ACCRUAL", BigDecimal.valueOf(400), LocalDate.now()
			)
		);


  Map<UUID, String> memberNames = new HashMap<>();
		AttributionStatement statement = service.computeAttribution(transactions, memberNames);

		assertEquals(2, statement.getMemberStats().size());
		MemberStats member1Stats = statement.getMemberStats().stream()
			.filter(s -> s.getMemberId().equals(memberId1))
			.findFirst()
			.orElse(null);
		assertNotNull(member1Stats);
		assertEquals(BigDecimal.valueOf(10000), member1Stats.getTotalContributions().getAmount());

		MemberStats member2Stats = statement.getMemberStats().stream()
			.filter(s -> s.getMemberId().equals(memberId2))
			.findFirst()
			.orElse(null);
		assertNotNull(member2Stats);
		assertEquals(BigDecimal.valueOf(8000), member2Stats.getTotalContributions().getAmount());
		assertEquals(BigDecimal.valueOf(400), member2Stats.getTotalInterestEarned().getAmount());
	}

	@Test
	public void computeAttributionWithEmptyTransactionList() {
		List<LedgerServicePort.TransactionData> transactions = Collections.emptyList();
  Map<UUID, String> memberNames = new HashMap<>();

		AttributionStatement statement = service.computeAttribution(transactions, memberNames);

		assertEquals(0, statement.getMemberStats().size());
	}

	@Test
	public void computeAttributionHandlesLoanRequestTransactionType() {
		UUID groupId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();

		List<LedgerServicePort.TransactionData> transactions = Arrays.asList(
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId, groupId, "CONTRIBUTION", BigDecimal.valueOf(5000), LocalDate.now()
			),
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId, groupId, "LOAN_REQUEST", BigDecimal.valueOf(10000), LocalDate.now()
			),
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId, groupId, "LOAN_DISBURSEMENT", BigDecimal.valueOf(8000), LocalDate.now()
			)
		);

  Map<UUID, String> memberNames = new HashMap<>();
		AttributionStatement statement = service.computeAttribution(transactions, memberNames);

		assertEquals(1, statement.getMemberStats().size());
		MemberStats stats = statement.getMemberStats().get(0);
		assertEquals(BigDecimal.valueOf(5000), stats.getTotalContributions().getAmount());
		assertEquals(BigDecimal.valueOf(10000), stats.getTotalLoansRequested().getAmount());
		assertEquals(BigDecimal.valueOf(8000), stats.getTotalLoansDisbursed().getAmount());
	}

	@Test
	public void computeAttributionThrowsNPEWhenTransactionsIsNull() {
		Map<UUID, String> memberNames = new HashMap<>();
		assertThrows(NullPointerException.class,
			() -> service.computeAttribution(null, memberNames));
	}

	@Test
	public void computeAttributionThrowsNPEWhenMemberNamesIsNull() {
		UUID groupId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();
		List<LedgerServicePort.TransactionData> transactions = Arrays.asList(
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId, groupId, "CONTRIBUTION", java.math.BigDecimal.valueOf(1000), java.time.LocalDate.now()
			)
		);
		assertThrows(NullPointerException.class, 
			() -> service.computeAttribution(transactions, null));
	}
}