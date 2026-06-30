package tz.co.kobatrust.analytics.domain.service;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analytics.application.port.LoanServicePort;
import tz.co.kobatrust.analytics.domain.value.Arrears;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ArrearsServiceTest {

	private final ArrearsService service = new ArrearsService();

	@Test
	public void computeArrearsForGroupWithOverdueLoans() {
		UUID groupId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();
		LocalDate today = LocalDate.now();

		LoanServicePort.LoanData overdueLoan1 = new LoanServicePort.LoanData(
			UUID.randomUUID(), memberId, groupId, BigDecimal.valueOf(5000),
			"OVERDUE", today.minusDays(60), today.minusDays(30),
			BigDecimal.valueOf(250), BigDecimal.valueOf(100)
		);

		LoanServicePort.LoanData overdueLoan2 = new LoanServicePort.LoanData(
			UUID.randomUUID(), memberId, groupId, BigDecimal.valueOf(3000),
			"OVERDUE", today.minusDays(45), today.minusDays(15),
			BigDecimal.valueOf(150), BigDecimal.valueOf(50)
		);

		List<Arrears> arrears = service.computeArrearsForGroup(Arrays.asList(overdueLoan1, overdueLoan2));

		assertEquals(1, arrears.size());
		Arrears memberArrears = arrears.get(0);
		assertEquals(memberId, memberArrears.getMemberId());
		assertEquals(2, memberArrears.getMemberArrearsCount());
		assertEquals(BigDecimal.valueOf(550), memberArrears.getTotalOutstanding().getAmount()); // 250+100+150+50
		assertEquals(30, memberArrears.getMaxDaysOverdue()); // max between 30 and 15
	}

	@Test
	public void computeArrearsIgnoresNonOverdueLoans() {
		UUID groupId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();
		LocalDate today = LocalDate.now();

		LoanServicePort.LoanData activeLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(), memberId, groupId, BigDecimal.valueOf(5000),
			"ACTIVE", today, today.plusDays(30),
			BigDecimal.valueOf(250), BigDecimal.ZERO
		);

		LoanServicePort.LoanData settledLoan = new LoanServicePort.LoanData(
			UUID.randomUUID(), memberId, groupId, BigDecimal.valueOf(3000),
			"SETTLED", today.minusDays(60), today.minusDays(30),
			BigDecimal.valueOf(150), BigDecimal.ZERO
		);

		List<Arrears> arrears = service.computeArrearsForGroup(Arrays.asList(activeLoan, settledLoan));

		assertEquals(0, arrears.size());
	}

	@Test
	public void computeArrearsWithMultipleMembersOverdue() {
		UUID groupId = UUID.randomUUID();
		UUID memberId1 = UUID.randomUUID();
		UUID memberId2 = UUID.randomUUID();
		LocalDate today = LocalDate.now();

		LoanServicePort.LoanData loan1 = new LoanServicePort.LoanData(
			UUID.randomUUID(), memberId1, groupId, BigDecimal.valueOf(5000),
			"OVERDUE", today.minusDays(60), today.minusDays(30),
			BigDecimal.valueOf(250), BigDecimal.valueOf(100)
		);

		LoanServicePort.LoanData loan2 = new LoanServicePort.LoanData(
			UUID.randomUUID(), memberId2, groupId, BigDecimal.valueOf(3000),
			"OVERDUE", today.minusDays(45), today.minusDays(20),
			BigDecimal.valueOf(150), BigDecimal.valueOf(50)
		);

		List<Arrears> arrears = service.computeArrearsForGroup(Arrays.asList(loan1, loan2));

		assertEquals(2, arrears.size());
		assertTrue(arrears.stream().anyMatch(a -> a.getMemberId().equals(memberId1)));
		assertTrue(arrears.stream().anyMatch(a -> a.getMemberId().equals(memberId2)));
	}

	@Test
	public void computeArrearsWithEmptyLoanList() {
		List<Arrears> arrears = service.computeArrearsForGroup(Collections.emptyList());

		assertEquals(0, arrears.size());
	}

	@Test
	public void computeArrearsCalculatesMaxDaysOverdueCorrectly() {
		UUID groupId = UUID.randomUUID();
		UUID memberId = UUID.randomUUID();
		LocalDate today = LocalDate.now();

		LoanServicePort.LoanData loan1 = new LoanServicePort.LoanData(
			UUID.randomUUID(), memberId, groupId, BigDecimal.valueOf(5000),
			"OVERDUE", today.minusDays(100), today.minusDays(70),
			BigDecimal.valueOf(250), BigDecimal.valueOf(100)
		);

		LoanServicePort.LoanData loan2 = new LoanServicePort.LoanData(
			UUID.randomUUID(), memberId, groupId, BigDecimal.valueOf(3000),
			"OVERDUE", today.minusDays(40), today.minusDays(20),
			BigDecimal.valueOf(150), BigDecimal.valueOf(50)
		);

		List<Arrears> arrears = service.computeArrearsForGroup(Arrays.asList(loan1, loan2));

		assertEquals(1, arrears.size());
		// The first loan ended 70 days ago (today - minusDays(70)), so days overdue = 70
		assertEquals(70, arrears.get(0).getMaxDaysOverdue());
	}

	@Test
	public void computeArrearsForGroupThrowsNPEWhenLoansIsNull() {
		assertThrows(NullPointerException.class, () -> service.computeArrearsForGroup(null));
	}
}
