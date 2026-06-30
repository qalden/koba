package tz.co.kobatrust.analytics.application.usecase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;
import tz.co.kobatrust.analytics.api.dto.request.GetLoanFunnelRequest;
import tz.co.kobatrust.analytics.api.dto.response.LoanFunnelResponse;
import tz.co.kobatrust.analytics.application.port.LoanServicePort;
import tz.co.kobatrust.analytics.domain.service.LoanFunnelService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Unit tests for GetLoanFunnelUseCase.
 * Tests loan funnel computation: requested → approved → disbursed pipeline.
 * Validates approval and disbursement rates with BigDecimal precision.
 * Uses Mockito mocking without Spring context.
 */
@ExtendWith(MockitoExtension.class)
public class GetLoanFunnelUseCaseTest {

	@Mock
	private LoanServicePort loanServicePort;

	private GetLoanFunnelUseCase useCase;
	private LoanFunnelService loanFunnelService;

	@BeforeEach
	public void setUp() {
		loanFunnelService = new LoanFunnelService();
		useCase = new GetLoanFunnelUseCase(loanServicePort, loanFunnelService);
	}

	@Test
	public void computesFunnelCorrectly() {
		UUID groupId = UUID.randomUUID();
		UUID memberId1 = UUID.randomUUID();
		UUID memberId2 = UUID.randomUUID();
		UUID memberId3 = UUID.randomUUID();

		// Loan 1: ACTIVE (approved and disbursed)
		LoanServicePort.LoanData activeLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(),
			memberId1,
			groupId,
			new BigDecimal("10000"),
			"ACTIVE",
			LocalDate.now().minusDays(30), // disbursementDate
			LocalDate.now().plusDays(30), // endDate
			new BigDecimal("500"),
			new BigDecimal("100")
		);

		// Loan 2: OVERDUE (approved and disbursed)
		LoanServicePort.LoanData overdueLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(),
			memberId2,
			groupId,
			new BigDecimal("8000"),
			"OVERDUE",
			LocalDate.now().minusDays(60), // disbursementDate
			LocalDate.now().minusDays(10), // endDate
			new BigDecimal("400"),
			new BigDecimal("80")
		);

		// Loan 3: SETTLED (approved and disbursed)
		LoanServicePort.LoanData settledLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(),
			memberId3,
			groupId,
			new BigDecimal("5000"),
			"SETTLED",
			LocalDate.now().minusDays(90), // disbursementDate
			LocalDate.now().minusDays(45), // endDate
			new BigDecimal("250"),
			new BigDecimal("50")
		);

		when(loanServicePort.findLoansByGroupId(groupId))
			.thenReturn(Flux.just(activeLoan, overdueLoan, settledLoan));

		GetLoanFunnelRequest request = new GetLoanFunnelRequest(groupId);

		StepVerifier.create(useCase.execute(request))
			.assertNext(response -> {
				// Requested = all 3 loans
				assertThat(response.requestedCount()).isEqualTo(3);

				// Approved = ACTIVE + OVERDUE + SETTLED = 3
				assertThat(response.approvedCount()).isEqualTo(3);

				// Disbursed = all have disbursement dates = 3
				assertThat(response.disbursedCount()).isEqualTo(3);

				// Approval rate = 3/3 = 1.0000
				assertThat(response.approvalRate()).isEqualTo(new BigDecimal("1.0000"));

				// Disbursement rate = 3/3 = 1.0000
				assertThat(response.disbursementRate()).isEqualTo(new BigDecimal("1.0000"));
			})
			.verifyComplete();
	}

	@Test
	public void computesRatesWithBigDecimalPrecision() {
		UUID groupId = UUID.randomUUID();

		// Create 7 loans: 7 requested, 7 approved (ACTIVE status), but only 3 disbursed
		// This tests disbursement rate = 3/7 = 0.4286 (rounded HALF_UP to 4 decimals)
		LoanServicePort.LoanData[] loanArray = new LoanServicePort.LoanData[7];
		for (int i = 0; i < 7; i++) {
			loanArray[i] = new LoanServicePort.LoanData(
				UUID.randomUUID(),
				UUID.randomUUID(),
				groupId,
				new BigDecimal("10000"),
				"ACTIVE", // All approved
				i < 3 ? LocalDate.now().minusDays(10) : null, // Only first 3 have disbursement dates
				LocalDate.now().plusDays(30), // endDate
				new BigDecimal("500"),
				new BigDecimal("100")
			);
		}

		when(loanServicePort.findLoansByGroupId(groupId))
			.thenReturn(Flux.fromArray(loanArray));

		GetLoanFunnelRequest request = new GetLoanFunnelRequest(groupId);

		StepVerifier.create(useCase.execute(request))
			.assertNext(response -> {
				// Requested = 7
				assertThat(response.requestedCount()).isEqualTo(7);

				// Approved = 7 (all ACTIVE)
				assertThat(response.approvedCount()).isEqualTo(7);

				// Disbursed = 3 (only first 3 have disbursement dates)
				assertThat(response.disbursedCount()).isEqualTo(3);

				// Approval rate = 7/7 = 1.0000
				assertThat(response.approvalRate()).isEqualTo(new BigDecimal("1.0000"));

				// Disbursement rate = 3/7 = 0.4286 (HALF_UP rounding to 4 decimals)
				assertThat(response.disbursementRate()).isEqualTo(new BigDecimal("0.4286"));
			})
			.verifyComplete();
	}

	@Test
	public void handlesDisbursementRateWithApprovedButNotDisbursed() {
		UUID groupId = UUID.randomUUID();
		UUID memberId1 = UUID.randomUUID();
		UUID memberId2 = UUID.randomUUID();

		// Active loan (approved + disbursed)
		LoanServicePort.LoanData disbursedLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(),
			memberId1,
			groupId,
			new BigDecimal("10000"),
			"ACTIVE",
			LocalDate.now().minusDays(5), // disbursementDate
			LocalDate.now().plusDays(25), // endDate
			new BigDecimal("500"),
			new BigDecimal("0")
		);

		// Active loan but not yet disbursed
		LoanServicePort.LoanData approvedNotDisbursedLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(),
			memberId2,
			groupId,
			new BigDecimal("5000"),
			"ACTIVE",
			null, // No disbursement date yet
			LocalDate.now().plusDays(30), // endDate
			new BigDecimal("0"),
			new BigDecimal("0")
		);

		when(loanServicePort.findLoansByGroupId(groupId))
			.thenReturn(Flux.just(disbursedLoan, approvedNotDisbursedLoan));

		GetLoanFunnelRequest request = new GetLoanFunnelRequest(groupId);

		StepVerifier.create(useCase.execute(request))
			.assertNext(response -> {
				// Requested = 2 (both)
				assertThat(response.requestedCount()).isEqualTo(2);

				// Approved = 2 (both ACTIVE)
				assertThat(response.approvedCount()).isEqualTo(2);

				// Disbursed = 1 (only disbursedLoan has disbursement date)
				assertThat(response.disbursedCount()).isEqualTo(1);

				// Approval rate = 2/2 = 1.0000
				assertThat(response.approvalRate()).isEqualTo(new BigDecimal("1.0000"));

				// Disbursement rate = 1/2 = 0.5000
				assertThat(response.disbursementRate()).isEqualTo(new BigDecimal("0.5000"));
			})
			.verifyComplete();
	}

	@Test
	public void returnsZeroRatesWhenNoLoans() {
		UUID groupId = UUID.randomUUID();

		when(loanServicePort.findLoansByGroupId(groupId))
			.thenReturn(Flux.empty());

		GetLoanFunnelRequest request = new GetLoanFunnelRequest(groupId);

		StepVerifier.create(useCase.execute(request))
			.assertNext(response -> {
				assertThat(response.requestedCount()).isEqualTo(0);
				assertThat(response.approvedCount()).isEqualTo(0);
				assertThat(response.disbursedCount()).isEqualTo(0);
				assertThat(response.approvalRate()).isEqualTo(BigDecimal.ZERO);
				assertThat(response.disbursementRate()).isEqualTo(BigDecimal.ZERO);
			})
			.verifyComplete();
	}
}
