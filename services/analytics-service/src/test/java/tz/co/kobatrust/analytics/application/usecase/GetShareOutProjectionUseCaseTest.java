package tz.co.kobatrust.analytics.application.usecase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tz.co.kobatrust.analytics.api.dto.request.GetShareOutProjectionRequest;
import tz.co.kobatrust.analytics.api.dto.response.ShareOutProjectionResponse;
import tz.co.kobatrust.analytics.application.port.IdentityServicePort;
import tz.co.kobatrust.analytics.application.port.LedgerServicePort;
import tz.co.kobatrust.analytics.domain.service.ShareOutProjectionService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Unit tests for GetShareOutProjectionUseCase.
 * Tests orchestration logic and critical denominator behavior.
 * Verifies that projections use full group contributions when filtering output.
 * Uses Mockito mocking without Spring context.
 */
@ExtendWith(MockitoExtension.class)
public class GetShareOutProjectionUseCaseTest {

	@Mock
	private LedgerServicePort ledgerServicePort;

	@Mock
	private IdentityServicePort identityServicePort;

	private GetShareOutProjectionUseCase useCase;
	private ShareOutProjectionService shareOutProjectionService;

	@BeforeEach
	public void setUp() {
		shareOutProjectionService = new ShareOutProjectionService();
		useCase = new GetShareOutProjectionUseCase(ledgerServicePort, shareOutProjectionService, identityServicePort);
	}

	@Test
	public void projectionUsesFullGroupDenominatorWhenMemberIdProvided() {
		UUID groupId = UUID.randomUUID();
		UUID member1Id = UUID.randomUUID();
		UUID member2Id = UUID.randomUUID();

		// Current pool balance
		BigDecimal currentPoolBalance = new BigDecimal("10000");

		// Member 1: contributed 6000 TZS (60%)
		LedgerServicePort.TransactionData member1Contribution = new LedgerServicePort.TransactionData(
			UUID.randomUUID(),
			member1Id,
			groupId,
			"CONTRIBUTION",
			new BigDecimal("6000"),
			LocalDate.now().minusDays(30)
		);

		// Member 2: contributed 4000 TZS (40%)
		// Total group contributions = 10000 TZS
		LedgerServicePort.TransactionData member2Contribution = new LedgerServicePort.TransactionData(
			UUID.randomUUID(),
			member2Id,
			groupId,
			"CONTRIBUTION",
			new BigDecimal("4000"),
			LocalDate.now().minusDays(20)
		);

		when(ledgerServicePort.getGroupBalance(groupId))
			.thenReturn(Mono.just(currentPoolBalance));

		when(ledgerServicePort.findTransactionsByGroupId(groupId))
			.thenReturn(Flux.just(member1Contribution, member2Contribution));

		when(identityServicePort.getMembersByGroupId(groupId))
			.thenReturn(Flux.just(
				new IdentityServicePort.MemberData(member1Id, "Member 1", "m1@test.com", "ACTIVE"),
				new IdentityServicePort.MemberData(member2Id, "Member 2", "m2@test.com", "ACTIVE")
			));

		// Request projections filtered to member 1 only
		GetShareOutProjectionRequest request = new GetShareOutProjectionRequest(groupId, member1Id);

		StepVerifier.create(useCase.execute(request))
			.assertNext(response -> {
				// Should have exactly 1 projection (filtered to member 1)
				assertThat(response.projections()).hasSize(1);
				assertThat(response.projections().get(0).memberId()).isEqualTo(member1Id);

				// Member 1's projected share should be 60% of pool (6000/10000 * 10000 = 6000)
				// NOT 100% (which would happen if denominator collapsed to just member 1's contributions)
				// Use compareTo for BigDecimal comparison instead of equals
				assertThat(response.projections().get(0).projectedShareOutAmount().compareTo(new BigDecimal("6000"))).isEqualTo(0);

				// Verify the full group denominator was used by checking the expected contributions
				assertThat(response.projections().get(0).expectedFutureContributions().compareTo(new BigDecimal("6000"))).isEqualTo(0);

				// Current pool balance should remain unchanged
				assertThat(response.currentPoolBalance()).isEqualTo(currentPoolBalance);
			})
			.verifyComplete();
	}

	@Test
	public void projectionsWithUnequalContributionsDistributePoolCorrectly() {
		UUID groupId = UUID.randomUUID();
		UUID member1Id = UUID.randomUUID();
		UUID member2Id = UUID.randomUUID();
		UUID member3Id = UUID.randomUUID();

		BigDecimal currentPoolBalance = new BigDecimal("20000");

		// Member 1: 5000 (25%)
		// Member 2: 10000 (50%)
		// Member 3: 5000 (25%)
		// Total: 20000
		LedgerServicePort.TransactionData txn1 = new LedgerServicePort.TransactionData(
			UUID.randomUUID(),
			member1Id,
			groupId,
			"CONTRIBUTION",
			new BigDecimal("5000"),
			LocalDate.now().minusDays(30)
		);

		LedgerServicePort.TransactionData txn2 = new LedgerServicePort.TransactionData(
			UUID.randomUUID(),
			member2Id,
			groupId,
			"CONTRIBUTION",
			new BigDecimal("10000"),
			LocalDate.now().minusDays(30)
		);

		LedgerServicePort.TransactionData txn3 = new LedgerServicePort.TransactionData(
			UUID.randomUUID(),
			member3Id,
			groupId,
			"CONTRIBUTION",
			new BigDecimal("5000"),
			LocalDate.now().minusDays(30)
		);

		when(ledgerServicePort.getGroupBalance(groupId))
			.thenReturn(Mono.just(currentPoolBalance));

		when(ledgerServicePort.findTransactionsByGroupId(groupId))
			.thenReturn(Flux.just(txn1, txn2, txn3));

		when(identityServicePort.getMembersByGroupId(groupId))
			.thenReturn(Flux.just(
				new IdentityServicePort.MemberData(member1Id, "Member 1", "m1@test.com", "ACTIVE"),
				new IdentityServicePort.MemberData(member2Id, "Member 2", "m2@test.com", "ACTIVE"),
				new IdentityServicePort.MemberData(member3Id, "Member 3", "m3@test.com", "ACTIVE")
			));

		GetShareOutProjectionRequest request = new GetShareOutProjectionRequest(groupId, null);

		StepVerifier.create(useCase.execute(request))
			.assertNext(response -> {
				// Should have 3 projections when no member filter
				assertThat(response.projections()).hasSize(3);

				// Member 1: 5000/20000 * 20000 = 5000 (25%)
				var member1Projection = response.projections().stream()
					.filter(p -> p.memberId().equals(member1Id))
					.findFirst();
				assertThat(member1Projection).isPresent();
				assertThat(member1Projection.get().projectedShareOutAmount().compareTo(new BigDecimal("5000"))).isEqualTo(0);

				// Member 2: 10000/20000 * 20000 = 10000 (50%)
				var member2Projection = response.projections().stream()
					.filter(p -> p.memberId().equals(member2Id))
					.findFirst();
				assertThat(member2Projection).isPresent();
				assertThat(member2Projection.get().projectedShareOutAmount().compareTo(new BigDecimal("10000"))).isEqualTo(0);

				// Member 3: 5000/20000 * 20000 = 5000 (25%)
				var member3Projection = response.projections().stream()
					.filter(p -> p.memberId().equals(member3Id))
					.findFirst();
				assertThat(member3Projection).isPresent();
				assertThat(member3Projection.get().projectedShareOutAmount().compareTo(new BigDecimal("5000"))).isEqualTo(0);

				// Verify total pool stays the same
				assertThat(response.currentPoolBalance()).isEqualTo(currentPoolBalance);
			})
			.verifyComplete();
	}

	@Test
	public void filtersByMemberWhenMemberIdProvided() {
		UUID groupId = UUID.randomUUID();
		UUID member1Id = UUID.randomUUID();
		UUID member2Id = UUID.randomUUID();

		BigDecimal currentPoolBalance = new BigDecimal("15000");

		LedgerServicePort.TransactionData txn1 = new LedgerServicePort.TransactionData(
			UUID.randomUUID(),
			member1Id,
			groupId,
			"CONTRIBUTION",
			new BigDecimal("7500"),
			LocalDate.now().minusDays(30)
		);

		LedgerServicePort.TransactionData txn2 = new LedgerServicePort.TransactionData(
			UUID.randomUUID(),
			member2Id,
			groupId,
			"CONTRIBUTION",
			new BigDecimal("7500"),
			LocalDate.now().minusDays(30)
		);

		when(ledgerServicePort.getGroupBalance(groupId))
			.thenReturn(Mono.just(currentPoolBalance));

		when(ledgerServicePort.findTransactionsByGroupId(groupId))
			.thenReturn(Flux.just(txn1, txn2));

		when(identityServicePort.getMembersByGroupId(groupId))
			.thenReturn(Flux.just(
				new IdentityServicePort.MemberData(member1Id, "Member 1", "m1@test.com", "ACTIVE"),
				new IdentityServicePort.MemberData(member2Id, "Member 2", "m2@test.com", "ACTIVE")
			));

		// Request only member 2's projection
		GetShareOutProjectionRequest request = new GetShareOutProjectionRequest(groupId, member2Id);

		StepVerifier.create(useCase.execute(request))
			.assertNext(response -> {
				// Should only have 1 projection
				assertThat(response.projections()).hasSize(1);
				assertThat(response.projections().get(0).memberId()).isEqualTo(member2Id);
				assertThat(response.projections().get(0).memberName()).isEqualTo("Member 2");

				// Member 2's share: 7500/15000 * 15000 = 7500 (50%)
				assertThat(response.projections().get(0).projectedShareOutAmount().compareTo(new BigDecimal("7500"))).isEqualTo(0);
			})
			.verifyComplete();
	}

	@Test
	public void handlesZeroContributionsGracefully() {
		UUID groupId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();

		BigDecimal currentPoolBalance = new BigDecimal("5000");

		// Member with no contributions, only a loan disbursement transaction
		LedgerServicePort.TransactionData loanTransactionOnly = new LedgerServicePort.TransactionData(
			UUID.randomUUID(),
			memberId,
			groupId,
			"LOAN_DISBURSEMENT",
			new BigDecimal("2000"),
			LocalDate.now().minusDays(10)
		);

		when(ledgerServicePort.getGroupBalance(groupId))
			.thenReturn(Mono.just(currentPoolBalance));

		when(ledgerServicePort.findTransactionsByGroupId(groupId))
			.thenReturn(Flux.just(loanTransactionOnly));

		when(identityServicePort.getMembersByGroupId(groupId))
			.thenReturn(Flux.just(new IdentityServicePort.MemberData(memberId, "Member", "m@test.com", "ACTIVE")));

		GetShareOutProjectionRequest request = new GetShareOutProjectionRequest(groupId, null);

		StepVerifier.create(useCase.execute(request))
			.assertNext(response -> {
				// ShareOutProjectionService processes all transactions that are seen
				// Members with non-contribution transactions are still included in projections with zero contributions
				assertThat(response.projections()).hasSize(1);
				assertThat(response.projections().get(0).memberId()).isEqualTo(memberId);
				assertThat(response.projections().get(0).expectedFutureContributions().compareTo(BigDecimal.ZERO)).isEqualTo(0);
				assertThat(response.projections().get(0).projectedShareOutAmount().compareTo(BigDecimal.ZERO)).isEqualTo(0);
				assertThat(response.currentPoolBalance()).isEqualTo(currentPoolBalance);
			})
			.verifyComplete();
	}

	@Test
	public void multipleMembersWithSameContributionsSplitPoolEvenly() {
		UUID groupId = UUID.randomUUID();
		UUID member1Id = UUID.randomUUID();
		UUID member2Id = UUID.randomUUID();

		BigDecimal currentPoolBalance = new BigDecimal("10000");

		// Both members contributed equally
		LedgerServicePort.TransactionData txn1 = new LedgerServicePort.TransactionData(
			UUID.randomUUID(),
			member1Id,
			groupId,
			"CONTRIBUTION",
			new BigDecimal("5000"),
			LocalDate.now().minusDays(30)
		);

		LedgerServicePort.TransactionData txn2 = new LedgerServicePort.TransactionData(
			UUID.randomUUID(),
			member2Id,
			groupId,
			"CONTRIBUTION",
			new BigDecimal("5000"),
			LocalDate.now().minusDays(30)
		);

		when(ledgerServicePort.getGroupBalance(groupId))
			.thenReturn(Mono.just(currentPoolBalance));

		when(ledgerServicePort.findTransactionsByGroupId(groupId))
			.thenReturn(Flux.just(txn1, txn2));

		when(identityServicePort.getMembersByGroupId(groupId))
			.thenReturn(Flux.just(
				new IdentityServicePort.MemberData(member1Id, "Member 1", "m1@test.com", "ACTIVE"),
				new IdentityServicePort.MemberData(member2Id, "Member 2", "m2@test.com", "ACTIVE")
			));

		GetShareOutProjectionRequest request = new GetShareOutProjectionRequest(groupId, null);

		StepVerifier.create(useCase.execute(request))
			.assertNext(response -> {
				assertThat(response.projections()).hasSize(2);

				// Both should get 50% of pool
				for (var projection : response.projections()) {
					assertThat(projection.projectedShareOutAmount().compareTo(new BigDecimal("5000"))).isEqualTo(0);
				}
			})
			.verifyComplete();
	}
}
