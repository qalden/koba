package tz.co.kobatrust.analytics.application.usecase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tz.co.kobatrust.analytics.api.dto.request.GetArrearsRequest;
import tz.co.kobatrust.analytics.api.dto.response.ArrearsResponse;
import tz.co.kobatrust.analytics.application.port.IdentityServicePort;
import tz.co.kobatrust.analytics.application.port.LoanServicePort;
import tz.co.kobatrust.analytics.domain.service.ArrearsService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Unit tests for GetArrearsUseCase.
 * Tests orchestration logic and critical filtering behavior.
 * Uses Mockito mocking without Spring context.
 */
@ExtendWith(MockitoExtension.class)
public class GetArrearsUseCaseTest {

	@Mock
	private LoanServicePort loanServicePort;

	@Mock
	private IdentityServicePort identityServicePort;

	private GetArrearsUseCase useCase;
	private ArrearsService arrearsService;

	@BeforeEach
	public void setUp() {
		arrearsService = new ArrearsService();
		useCase = new GetArrearsUseCase(loanServicePort, arrearsService, identityServicePort);
	}

	@Test
	public void filtersByGroupIdWhenMemberIdProvided() {
		UUID groupId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();
		UUID otherGroupId = UUID.randomUUID();

		// Loan in requested group - OVERDUE with interest and penalties
		LoanServicePort.LoanData loanInGroup = new LoanServicePort.LoanData(
			UUID.randomUUID(),
			memberId,
			groupId,
			new BigDecimal("10000"),
			"OVERDUE",
			LocalDate.now().minusDays(45),
			LocalDate.now().minusDays(5),
			new BigDecimal("500"),
			new BigDecimal("100")
		);

		// Loan in different group - should be filtered out even if it's OVERDUE
		LoanServicePort.LoanData loanInOtherGroup = new LoanServicePort.LoanData(
			UUID.randomUUID(),
			memberId,
			otherGroupId,
			new BigDecimal("5000"),
			"OVERDUE",
			LocalDate.now().minusDays(50),
			LocalDate.now().minusDays(35),
			new BigDecimal("250"),
			new BigDecimal("50")
		);

		when(loanServicePort.findLoansByBorrowerId(memberId))
			.thenReturn(Flux.just(loanInGroup, loanInOtherGroup));

		when(identityServicePort.getMembersByGroupId(groupId))
			.thenReturn(Flux.just(new IdentityServicePort.MemberData(memberId, "Member Name", "email@test.com", "ACTIVE")));

		GetArrearsRequest request = new GetArrearsRequest(groupId, memberId);

		StepVerifier.create(useCase.execute(request))
			.assertNext(response -> {
				// Only loans from requested group should appear in results
				assertThat(response.memberArrears()).hasSize(1);
				assertThat(response.memberArrears().get(0).memberId()).isEqualTo(memberId);
				assertThat(response.memberArrears().get(0).memberName()).isEqualTo("Member Name");

				// Total outstanding should only include interest + penalties for in-group loan (NOT principal)
				// loanInGroup: interest=500 + penalties=100 = 600
				BigDecimal expectedTotal = new BigDecimal("600");
				assertThat(response.totalOutstandingAcrossGroup()).isEqualTo(expectedTotal);

				// Verify arrears count (only 1 overdue loan in requested group)
				assertThat(response.memberArrears().get(0).arrearsCount()).isEqualTo(1);
			})
			.verifyComplete();
	}

	@Test
	public void groupScopedQueryFetchesAllLoansInGroup() {
		UUID groupId = UUID.randomUUID();
		UUID member1Id = UUID.randomUUID();
		UUID member2Id = UUID.randomUUID();

		// Two overdue loans from two different members in the same group
		LoanServicePort.LoanData member1OverdueLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(),
			member1Id,
			groupId,
			new BigDecimal("8000"),
			"OVERDUE",
			LocalDate.now().minusDays(40),
			LocalDate.now().minusDays(10),
			new BigDecimal("400"),
			new BigDecimal("80")
		);

		LoanServicePort.LoanData member2OverdueLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(),
			member2Id,
			groupId,
			new BigDecimal("12000"),
			"OVERDUE",
			LocalDate.now().minusDays(50),
			LocalDate.now().minusDays(20),
			new BigDecimal("600"),
			new BigDecimal("120")
		);

		// Active loan should be filtered out by ArrearsService
		LoanServicePort.LoanData activeLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(),
			member1Id,
			groupId,
			new BigDecimal("5000"),
			"ACTIVE",
			LocalDate.now().minusDays(10),
			LocalDate.now().plusDays(20),
			new BigDecimal("0"),
			new BigDecimal("0")
		);

		when(loanServicePort.findLoansByGroupId(groupId))
			.thenReturn(Flux.just(member1OverdueLoan, member2OverdueLoan, activeLoan));

		when(identityServicePort.getMembersByGroupId(groupId))
			.thenReturn(Flux.just(
				new IdentityServicePort.MemberData(member1Id, "Member 1", "m1@test.com", "ACTIVE"),
				new IdentityServicePort.MemberData(member2Id, "Member 2", "m2@test.com", "ACTIVE")
			));

		GetArrearsRequest request = new GetArrearsRequest(groupId, null);

		StepVerifier.create(useCase.execute(request))
			.assertNext(response -> {
				// Should have 2 members with arrears (not the active loan)
				assertThat(response.memberArrears()).hasSize(2);

				// Find member 1's arrears
				var member1Arrears = response.memberArrears().stream()
					.filter(a -> a.memberId().equals(member1Id))
					.findFirst();
				assertThat(member1Arrears).isPresent();
				// Outstanding = interest + penalties only (NOT principal)
				assertThat(member1Arrears.get().totalOutstanding()).isEqualTo(new BigDecimal("480")); // 400 + 80

				// Find member 2's arrears
				var member2Arrears = response.memberArrears().stream()
					.filter(a -> a.memberId().equals(member2Id))
					.findFirst();
				assertThat(member2Arrears).isPresent();
				// Outstanding = interest + penalties only (NOT principal)
				assertThat(member2Arrears.get().totalOutstanding()).isEqualTo(new BigDecimal("720")); // 600 + 120

				// Total should be sum of both members' arrears
				BigDecimal expectedTotal = new BigDecimal("1200"); // 480 + 720
				assertThat(response.totalOutstandingAcrossGroup()).isEqualTo(expectedTotal);
			})
			.verifyComplete();
	}

	@Test
	public void handlesMissingMemberNameGracefully() {
		UUID groupId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();

		LoanServicePort.LoanData overdueLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(),
			memberId,
			groupId,
			new BigDecimal("10000"),
			"OVERDUE",
			LocalDate.now().minusDays(45),
			LocalDate.now().minusDays(5),
			new BigDecimal("500"),
			new BigDecimal("100")
		);

		when(loanServicePort.findLoansByBorrowerId(memberId))
			.thenReturn(Flux.just(overdueLoan));

		// Return empty flux for members (member not found in identity service)
		when(identityServicePort.getMembersByGroupId(groupId))
			.thenReturn(Flux.empty());

		GetArrearsRequest request = new GetArrearsRequest(groupId, memberId);

		StepVerifier.create(useCase.execute(request))
			.assertNext(response -> {
				assertThat(response.memberArrears()).hasSize(1);
				// Should default to "Unknown" when member not found
				assertThat(response.memberArrears().get(0).memberName()).isEqualTo("Unknown");
			})
			.verifyComplete();
	}

	@Test
	public void returnsEmptyWhenNoOverdueLoans() {
		UUID groupId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();

		// Only active loans, no overdue
		LoanServicePort.LoanData activeLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(),
			memberId,
			groupId,
			new BigDecimal("10000"),
			"ACTIVE",
			LocalDate.now().minusDays(10),
			LocalDate.now().plusDays(30),
			new BigDecimal("0"),
			new BigDecimal("0")
		);

		when(loanServicePort.findLoansByBorrowerId(memberId))
			.thenReturn(Flux.just(activeLoan));

		when(identityServicePort.getMembersByGroupId(groupId))
			.thenReturn(Flux.just(new IdentityServicePort.MemberData(memberId, "Member Name", "email@test.com", "ACTIVE")));

		GetArrearsRequest request = new GetArrearsRequest(groupId, memberId);

		StepVerifier.create(useCase.execute(request))
			.assertNext(response -> {
				assertThat(response.memberArrears()).isEmpty();
				assertThat(response.totalOutstandingAcrossGroup()).isEqualTo(BigDecimal.ZERO);
			})
			.verifyComplete();
	}
}
