package tz.co.kobatrust.analytics.domain.service;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analytics.application.port.LoanServicePort;
import tz.co.kobatrust.analytics.domain.value.LoanFunnel;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class LoanFunnelServiceTest {

	private final LoanFunnelService service = new LoanFunnelService();

	@Test
	public void computeFunnelWithMixedLoanStatuses() {
		UUID groupId = UUID.randomUUID();
		UUID borrowerId1 = UUID.randomUUID();
		UUID borrowerId2 = UUID.randomUUID();

		LoanServicePort.LoanData activeLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(), borrowerId1, groupId, BigDecimal.valueOf(5000),
			"ACTIVE", LocalDate.now(), LocalDate.now().plusDays(30),
			BigDecimal.valueOf(250), BigDecimal.ZERO
		);

		LoanServicePort.LoanData overdueLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(), borrowerId1, groupId, BigDecimal.valueOf(3000),
			"OVERDUE", LocalDate.now().minusDays(60), LocalDate.now().minusDays(30),
			BigDecimal.valueOf(150), BigDecimal.valueOf(100)
		);

		LoanServicePort.LoanData settledLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(), borrowerId2, groupId, BigDecimal.valueOf(4000),
			"SETTLED", LocalDate.now().minusDays(90), LocalDate.now().minusDays(60),
			BigDecimal.valueOf(200), BigDecimal.ZERO
		);

		LoanFunnel funnel = service.computeFunnel(Arrays.asList(activeLoan, overdueLoan, settledLoan));

		assertEquals(3, funnel.getRequestedCount());
		assertEquals(3, funnel.getApprovedCount());
		assertEquals(3, funnel.getDisbursedCount());
	}

	@Test
	public void computeFunnelWithUndisbursedLoan() {
		UUID groupId = UUID.randomUUID();
		UUID borrowerId = UUID.randomUUID();

		LoanServicePort.LoanData disbursedLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(), borrowerId, groupId, BigDecimal.valueOf(5000),
			"ACTIVE", LocalDate.now(), LocalDate.now().plusDays(30),
			BigDecimal.valueOf(250), BigDecimal.ZERO
		);

		LoanServicePort.LoanData undisbursedLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(), borrowerId, groupId, BigDecimal.valueOf(3000),
			"ACTIVE", null, LocalDate.now().plusDays(60),
			BigDecimal.ZERO, BigDecimal.ZERO
		);

		LoanFunnel funnel = service.computeFunnel(Arrays.asList(disbursedLoan, undisbursedLoan));

		assertEquals(2, funnel.getRequestedCount());
		assertEquals(2, funnel.getApprovedCount());
		assertEquals(1, funnel.getDisbursedCount());
	}

	@Test
	public void computeFunnelWithRejectedLoan() {
		UUID groupId = UUID.randomUUID();
		UUID borrowerId = UUID.randomUUID();

		LoanServicePort.LoanData approvedLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(), borrowerId, groupId, BigDecimal.valueOf(5000),
			"ACTIVE", LocalDate.now(), LocalDate.now().plusDays(30),
			BigDecimal.valueOf(250), BigDecimal.ZERO
		);

		LoanServicePort.LoanData rejectedLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(), borrowerId, groupId, BigDecimal.valueOf(3000),
			"REJECTED", null, null,
			BigDecimal.ZERO, BigDecimal.ZERO
		);

		LoanFunnel funnel = service.computeFunnel(Arrays.asList(approvedLoan, rejectedLoan));

		assertEquals(2, funnel.getRequestedCount());
		assertEquals(1, funnel.getApprovedCount());
		assertEquals(1, funnel.getDisbursedCount());
	}

	@Test
	public void computeFunnelWithEmptyLoanList() {
		LoanFunnel funnel = service.computeFunnel(Collections.emptyList());

		assertEquals(0, funnel.getRequestedCount());
		assertEquals(0, funnel.getApprovedCount());
		assertEquals(0, funnel.getDisbursedCount());
	}

	@Test
	public void computeFunnelCalculatesRatesCorrectly() {
		UUID groupId = UUID.randomUUID();
		UUID borrowerId = UUID.randomUUID();

		LoanServicePort.LoanData loan1 = new LoanServicePort.LoanData(
			UUID.randomUUID(), borrowerId, groupId, BigDecimal.valueOf(5000),
			"ACTIVE", LocalDate.now(), LocalDate.now().plusDays(30),
			BigDecimal.valueOf(250), BigDecimal.ZERO
		);

		LoanServicePort.LoanData loan2 = new LoanServicePort.LoanData(
			UUID.randomUUID(), borrowerId, groupId, BigDecimal.valueOf(3000),
			"OVERDUE", LocalDate.now().minusDays(60), LocalDate.now().minusDays(30),
			BigDecimal.valueOf(150), BigDecimal.valueOf(100)
		);

		// 8 requested, 6 approved (1 pending), 6 disbursed (1 pending not disbursed)
		LoanServicePort.LoanData pendingLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(), borrowerId, groupId, BigDecimal.valueOf(2000),
			"PENDING", null, LocalDate.now().plusDays(45),
			BigDecimal.ZERO, BigDecimal.ZERO
		);

		LoanFunnel funnel = service.computeFunnel(Arrays.asList(loan1, loan2, pendingLoan));

		assertEquals(3, funnel.getRequestedCount());
		assertEquals(2, funnel.getApprovedCount());
		assertEquals(2, funnel.getDisbursedCount());
		// approval rate = 2/3 = 0.6667
		// disbursement rate = 2/2 = 1.0
	}

	@Test
	public void computeFunnelThrowsNPEWhenLoansIsNull() {
		assertThrows(NullPointerException.class, () -> service.computeFunnel(null));
	}
}
