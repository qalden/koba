package tz.co.kobatrust.analytics.domain.service;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analytics.application.port.LedgerServicePort;
import tz.co.kobatrust.analytics.domain.value.Money;
import tz.co.kobatrust.analytics.domain.value.ShareOutProjection;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ShareOutProjectionServiceTest {

	private final ShareOutProjectionService service = new ShareOutProjectionService();

	@Test
	public void computeProjectionsWithUnequalContributions() {
		UUID groupId = UUID.randomUUID();
		UUID memberId1 = UUID.randomUUID();
		UUID memberId2 = UUID.randomUUID();

		// Member 1 contributed 6000, Member 2 contributed 4000
		// Total = 10000
		// Pool balance = 5000
		// Member 1 should get: 5000 * (6000/10000) = 3000 (60%)
		// Member 2 should get: 5000 * (4000/10000) = 2000 (40%)
		List<LedgerServicePort.TransactionData> transactions = Arrays.asList(
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId1, groupId, "CONTRIBUTION", BigDecimal.valueOf(6000), LocalDate.now()
			),
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId2, groupId, "CONTRIBUTION", BigDecimal.valueOf(4000), LocalDate.now()
			)
		);

		Money currentPoolBalance = Money.of(BigDecimal.valueOf(5000));
		List<ShareOutProjection> projections = service.computeProjections(groupId, transactions, currentPoolBalance);

		assertEquals(2, projections.size());

		ShareOutProjection proj1 = projections.stream()
			.filter(p -> p.getMemberId().equals(memberId1))
			.findFirst()
			.orElse(null);
		assertNotNull(proj1);
		assertEquals(0, BigDecimal.valueOf(3000).compareTo(proj1.getProjectedShareOutAmount().getAmount()));

		ShareOutProjection proj2 = projections.stream()
			.filter(p -> p.getMemberId().equals(memberId2))
			.findFirst()
			.orElse(null);
		assertNotNull(proj2);
		assertEquals(0, BigDecimal.valueOf(2000).compareTo(proj2.getProjectedShareOutAmount().getAmount()));
	}

	@Test
	public void computeProjectionsWithEqualContributions() {
		UUID groupId = UUID.randomUUID();
		UUID memberId1 = UUID.randomUUID();
		UUID memberId2 = UUID.randomUUID();

		// Both members contributed 5000 each
		// Total = 10000
		// Pool balance = 4000
		// Each should get: 4000 * (5000/10000) = 2000 (50% each)
		List<LedgerServicePort.TransactionData> transactions = Arrays.asList(
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId1, groupId, "CONTRIBUTION", BigDecimal.valueOf(5000), LocalDate.now()
			),
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId2, groupId, "CONTRIBUTION", BigDecimal.valueOf(5000), LocalDate.now()
			)
		);

		Money currentPoolBalance = Money.of(BigDecimal.valueOf(4000));
		List<ShareOutProjection> projections = service.computeProjections(groupId, transactions, currentPoolBalance);

		assertEquals(2, projections.size());
		projections.forEach(p -> assertEquals(0, BigDecimal.valueOf(2000).compareTo(p.getProjectedShareOutAmount().getAmount())));
	}

	@Test
	public void computeProjectionsWithZeroContributions() {
		UUID groupId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();

		List<LedgerServicePort.TransactionData> transactions = Collections.emptyList();

		Money currentPoolBalance = Money.of(BigDecimal.valueOf(5000));
		List<ShareOutProjection> projections = service.computeProjections(groupId, transactions, currentPoolBalance);

		assertEquals(0, projections.size());
	}

	@Test
	public void computeProjectionsWithSingleMemberAllContributions() {
		UUID groupId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();

		List<LedgerServicePort.TransactionData> transactions = Collections.singletonList(
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId, groupId, "CONTRIBUTION", BigDecimal.valueOf(10000), LocalDate.now()
			)
		);

		Money currentPoolBalance = Money.of(BigDecimal.valueOf(5000));
		List<ShareOutProjection> projections = service.computeProjections(groupId, transactions, currentPoolBalance);

		assertEquals(1, projections.size());
		ShareOutProjection proj = projections.get(0);
		assertEquals(memberId, proj.getMemberId());
		// Single member contributed all 10000, so gets 100% of pool
		assertEquals(0, BigDecimal.valueOf(5000).compareTo(proj.getProjectedShareOutAmount().getAmount()));
	}

	@Test
	public void computeProjectionsIncludesAllMembersRegardlessOfFilter() {
		UUID groupId = UUID.randomUUID();
		UUID memberId1 = UUID.randomUUID();
		UUID memberId2 = UUID.randomUUID();
		UUID memberId3 = UUID.randomUUID();

		// Three members with different contributions
		// Member 1: 4000 (40%), Member 2: 3000 (30%), Member 3: 3000 (30%)
		List<LedgerServicePort.TransactionData> transactions = Arrays.asList(
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId1, groupId, "CONTRIBUTION", BigDecimal.valueOf(4000), LocalDate.now()
			),
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId2, groupId, "CONTRIBUTION", BigDecimal.valueOf(3000), LocalDate.now()
			),
			new LedgerServicePort.TransactionData(
				UUID.randomUUID(), memberId3, groupId, "CONTRIBUTION", BigDecimal.valueOf(3000), LocalDate.now()
			)
		);

		Money currentPoolBalance = Money.of(BigDecimal.valueOf(10000));
		List<ShareOutProjection> projections = service.computeProjections(groupId, transactions, currentPoolBalance);

		// All three members should be in the result (no filtering by memberId at service level)
		assertEquals(3, projections.size());

		ShareOutProjection proj1 = projections.stream().filter(p -> p.getMemberId().equals(memberId1)).findFirst().orElse(null);
		assertNotNull(proj1);
		assertEquals(0, BigDecimal.valueOf(4000).compareTo(proj1.getProjectedShareOutAmount().getAmount())); // 10000 * 0.4

		ShareOutProjection proj2 = projections.stream().filter(p -> p.getMemberId().equals(memberId2)).findFirst().orElse(null);
		assertNotNull(proj2);
		assertEquals(0, BigDecimal.valueOf(3000).compareTo(proj2.getProjectedShareOutAmount().getAmount())); // 10000 * 0.3

		ShareOutProjection proj3 = projections.stream().filter(p -> p.getMemberId().equals(memberId3)).findFirst().orElse(null);
		assertNotNull(proj3);
		assertEquals(0, BigDecimal.valueOf(3000).compareTo(proj3.getProjectedShareOutAmount().getAmount())); // 10000 * 0.3
	}

	@Test
	public void computeProjectionsThrowsNPEWhenGroupIdIsNull() {
		java.util.List<LedgerServicePort.TransactionData> transactions = java.util.Collections.emptyList();
		Money balance = Money.of(java.math.BigDecimal.ZERO);
		assertThrows(NullPointerException.class, () -> service.computeProjections(null, transactions, balance));
	}

	@Test
	public void computeProjectionsThrowsNPEWhenTransactionsIsNull() {
		java.util.UUID groupId = java.util.UUID.randomUUID();
		Money balance = Money.of(java.math.BigDecimal.ZERO);
		assertThrows(NullPointerException.class, () -> service.computeProjections(groupId, null, balance));
	}

	@Test
	public void computeProjectionsThrowsNPEWhenCurrentPoolBalanceIsNull() {
		java.util.UUID groupId = java.util.UUID.randomUUID();
		java.util.List<LedgerServicePort.TransactionData> transactions = java.util.Collections.emptyList();
		assertThrows(NullPointerException.class, () -> service.computeProjections(groupId, transactions, null));
	}
}
