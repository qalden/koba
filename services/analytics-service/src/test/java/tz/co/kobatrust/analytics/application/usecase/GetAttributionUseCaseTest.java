package tz.co.kobatrust.analytics.application.usecase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;
import tz.co.kobatrust.analytics.api.dto.request.GetAttributionRequest;
import tz.co.kobatrust.analytics.api.dto.response.AttributionResponse;
import tz.co.kobatrust.analytics.application.port.IdentityServicePort;
import tz.co.kobatrust.analytics.application.port.LedgerServicePort;
import tz.co.kobatrust.analytics.domain.service.AttributionService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Unit tests for GetAttributionUseCase.
 * Tests filtering by member ID, group-scoped queries, and member name enrichment.
 * Uses Mockito mocking without Spring context.
 */
@ExtendWith(MockitoExtension.class)
public class GetAttributionUseCaseTest {

	@Mock
	private LedgerServicePort ledgerServicePort;

	@Mock
	private IdentityServicePort identityServicePort;

	private GetAttributionUseCase useCase;
	private AttributionService attributionService;

	@BeforeEach
	public void setUp() {
		attributionService = new AttributionService();
		useCase = new GetAttributionUseCase(ledgerServicePort, attributionService, identityServicePort);
	}

	@Test
	public void filtersByMemberIdWhenProvided() {
		UUID groupId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();
		UUID otherMemberId = UUID.randomUUID();

		// Transactions for the requested member
		LedgerServicePort.TransactionData contribution = new LedgerServicePort.TransactionData(
			UUID.randomUUID(),
			memberId,
			groupId,
			"CONTRIBUTION",
			new BigDecimal("10000"),
			LocalDate.now()
		);

		LedgerServicePort.TransactionData interest = new LedgerServicePort.TransactionData(
			UUID.randomUUID(),
			memberId,
			groupId,
			"INTEREST_ACCRUAL",
			new BigDecimal("500"),
			LocalDate.now()
		);

		// Transactions for another member (should not be included)
		LedgerServicePort.TransactionData otherMemberContribution = new LedgerServicePort.TransactionData(
			UUID.randomUUID(),
			otherMemberId,
			groupId,
			"CONTRIBUTION",
			new BigDecimal("5000"),
			LocalDate.now()
		);

		when(ledgerServicePort.findTransactionsByMemberId(groupId, memberId))
			.thenReturn(Flux.just(contribution, interest));

		when(identityServicePort.getMembersByGroupId(groupId))
			.thenReturn(Flux.just(
				new IdentityServicePort.MemberData(memberId, "Alice", "alice@test.com", "ACTIVE"),
				new IdentityServicePort.MemberData(otherMemberId, "Bob", "bob@test.com", "ACTIVE")
			));

		GetAttributionRequest request = new GetAttributionRequest(groupId, memberId);

		StepVerifier.create(useCase.execute(request))
			.assertNext(response -> {
				// Should only have attribution for the requested member
				assertThat(response.memberAttribution()).hasSize(1);
				var attribution = response.memberAttribution().get(0);
				assertThat(attribution.memberId()).isEqualTo(memberId);
				assertThat(attribution.memberName()).isEqualTo("Alice");
				assertThat(attribution.totalContributions()).isEqualTo(new BigDecimal("10000"));
				assertThat(attribution.totalInterestEarned()).isEqualTo(new BigDecimal("500"));
			})
			.verifyComplete();
	}

	@Test
	public void enrichesWithMemberNames() {
		UUID groupId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();

		LedgerServicePort.TransactionData contribution = new LedgerServicePort.TransactionData(
			UUID.randomUUID(),
			memberId,
			groupId,
			"CONTRIBUTION",
			new BigDecimal("15000"),
			LocalDate.now()
		);

		when(ledgerServicePort.findTransactionsByGroupId(groupId))
			.thenReturn(Flux.just(contribution));

		when(identityServicePort.getMembersByGroupId(groupId))
			.thenReturn(Flux.just(new IdentityServicePort.MemberData(memberId, "Charlie", "charlie@test.com", "ACTIVE")));

		GetAttributionRequest request = new GetAttributionRequest(groupId, null);

		StepVerifier.create(useCase.execute(request))
			.assertNext(response -> {
				assertThat(response.memberAttribution()).hasSize(1);
				assertThat(response.memberAttribution().get(0).memberName()).isEqualTo("Charlie");
			})
			.verifyComplete();
	}

	@Test
	public void returnsEmptyWhenNoTransactions() {
		UUID groupId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();

		when(ledgerServicePort.findTransactionsByMemberId(groupId, memberId))
			.thenReturn(Flux.empty());

		when(identityServicePort.getMembersByGroupId(groupId))
			.thenReturn(Flux.just(new IdentityServicePort.MemberData(memberId, "Dave", "dave@test.com", "ACTIVE")));

		GetAttributionRequest request = new GetAttributionRequest(groupId, memberId);

		StepVerifier.create(useCase.execute(request))
			.assertNext(response -> {
				assertThat(response.memberAttribution()).isEmpty();
			})
			.verifyComplete();
	}

	@Test
	public void accumulatesTotalLoansRequested() {
		UUID groupId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();

		// Multiple loan request transactions
		LedgerServicePort.TransactionData loanRequest1 = new LedgerServicePort.TransactionData(
			UUID.randomUUID(),
			memberId,
			groupId,
			"LOAN_REQUEST",
			new BigDecimal("20000"),
			LocalDate.now()
		);

		LedgerServicePort.TransactionData loanRequest2 = new LedgerServicePort.TransactionData(
			UUID.randomUUID(),
			memberId,
			groupId,
			"LOAN_REQUEST",
			new BigDecimal("15000"),
			LocalDate.now()
		);

		when(ledgerServicePort.findTransactionsByMemberId(groupId, memberId))
			.thenReturn(Flux.just(loanRequest1, loanRequest2));

		when(identityServicePort.getMembersByGroupId(groupId))
			.thenReturn(Flux.just(new IdentityServicePort.MemberData(memberId, "Eve", "eve@test.com", "ACTIVE")));

		GetAttributionRequest request = new GetAttributionRequest(groupId, memberId);

		StepVerifier.create(useCase.execute(request))
			.assertNext(response -> {
				assertThat(response.memberAttribution()).hasSize(1);
				assertThat(response.memberAttribution().get(0).totalLoansRequested()).isEqualTo(new BigDecimal("35000"));
			})
			.verifyComplete();
	}
}
