package tz.co.kobatrust.loan.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.r2dbc.DataR2dbcTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import reactor.test.StepVerifier;
import tz.co.kobatrust.loan.domain.aggregate.Loan;
import tz.co.kobatrust.loan.domain.repository.LoanRepository;
import tz.co.kobatrust.loan.domain.value.LoanStatus;
import tz.co.kobatrust.loan.domain.value.LoanTerms;
import tz.co.kobatrust.loan.domain.value.Money;
import tz.co.kobatrust.loan.domain.value.PenaltyPolicy;
import tz.co.kobatrust.loan.infrastructure.messaging.NoOpEventPublisher;
import tz.co.kobatrust.loan.infrastructure.persistence.LoanRepositoryImpl;

@Testcontainers
@DataR2dbcTest
@Import({ LoanRepositoryImpl.class, NoOpEventPublisher.class })
public class LoanRepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15");

    @Autowired
    private LoanRepositoryImpl loanRepository;

    @Test
    public void saveLoanPersistsSuccessfully() {
        Loan loan = createTestLoan();

        StepVerifier.create(loanRepository.save(loan)).expectComplete().verify();
    }

    @Test
    public void findByIdRetrievesSavedLoan() {
        Loan loan = createTestLoan();
        UUID loanId = loan.getId();

        StepVerifier.create(
                loanRepository
                    .save(loan)
                    .then(loanRepository.findById(loanId))
            )
            .assertNext(retrieved -> {
                assertTrue(retrieved.isPresent());
                Loan found = retrieved.get();
                assertEquals(loanId, found.getId());
                assertEquals(LoanStatus.ACTIVE, found.getStatus());
                assertEquals(
                    BigDecimal.valueOf(500_000),
                    found.getTerms().getPrincipal().getAmount()
                );
            })
            .verifyComplete();
    }

    @Test
    public void findByIdReturnsEmptyForNonexistentLoan() {
        UUID nonexistentId = UUID.randomUUID();

        StepVerifier.create(loanRepository.findById(nonexistentId))
            .assertNext(retrieved -> assertTrue(retrieved.isEmpty()))
            .verifyComplete();
    }

    @Test
    public void findByBorrowerIdRetrievesAllLoansByBorrower() {
        UUID borrowerId = UUID.randomUUID();
        Loan loan1 = createTestLoanForBorrower(borrowerId);
        Loan loan2 = createTestLoanForBorrower(borrowerId);
        UUID otherBorrower = UUID.randomUUID();
        Loan loan3 = createTestLoanForBorrower(otherBorrower);

        StepVerifier.create(
                loanRepository.save(loan1)
                    .then(loanRepository.save(loan2))
                    .then(loanRepository.save(loan3))
                    .then(loanRepository.findByBorrowerId(borrowerId).collectList())
            )
            .assertNext(loans -> assertEquals(2, loans.size()))
            .verifyComplete();
    }

    @Test
    public void findByGroupIdRetrievesAllLoansByGroup() {
        UUID groupId = UUID.randomUUID();
        UUID borrowerId1 = UUID.randomUUID();
        UUID borrowerId2 = UUID.randomUUID();
        Loan loan1 = createTestLoanWithGroup(borrowerId1, groupId);
        Loan loan2 = createTestLoanWithGroup(borrowerId2, groupId);
        UUID otherGroup = UUID.randomUUID();
        Loan loan3 = createTestLoanWithGroup(borrowerId1, otherGroup);

        StepVerifier.create(
                loanRepository.save(loan1)
                    .then(loanRepository.save(loan2))
                    .then(loanRepository.save(loan3))
                    .then(loanRepository.findByGroupId(groupId).collectList())
            )
            .assertNext(loans -> assertEquals(2, loans.size()))
            .verifyComplete();
    }

    @Test
    public void findByStatusRetrievesAllLoansByStatus() {
        Loan activeLoan1 = createTestLoan();
        Loan activeLoan2 = createTestLoan();
        Loan settledLoan =
            Loan.createWithTerms(
                UUID.randomUUID(),
                UUID.randomUUID(),
                new LoanTerms(
                    Money.of(BigDecimal.valueOf(500_000)),
                    BigDecimal.valueOf(5.0),
                    30,
                    LocalDate.now(),
                    LocalDate.now().plusDays(90)
                ),
                new PenaltyPolicy(Money.of(BigDecimal.valueOf(5_000)), BigDecimal.valueOf(2.0))
            );
        settledLoan.settle(LocalDate.now());

        StepVerifier.create(
                loanRepository.save(activeLoan1)
                    .then(loanRepository.save(activeLoan2))
                    .then(loanRepository.save(settledLoan))
                    .then(loanRepository.findByStatus(LoanStatus.ACTIVE).collectList())
            )
            .assertNext(loans -> assertEquals(2, loans.size()))
            .verifyComplete();
    }

    @Test
    public void saveLoanWithInterestAndPenaltiesPersistState() {
        Loan loan = createTestLoan();
        loan.accrueInterestForCycle(1);
        loan.markOverdue(loan.getTerms().getEndDate().plusDays(5));

        StepVerifier.create(loanRepository.save(loan)
                .then(loanRepository.findById(loan.getId())))
            .assertNext(retrieved -> {
                assertTrue(retrieved.isPresent());
                Loan found = retrieved.get();
                assertTrue(found.getTotalInterestDue().isPositive());
                assertTrue(found.getTotalPenaltiesDue().isPositive());
                assertEquals(LoanStatus.OVERDUE, found.getStatus());
            })
            .verifyComplete();
    }

    private Loan createTestLoan() {
        return createTestLoanForBorrower(UUID.randomUUID());
    }

    private Loan createTestLoanForBorrower(UUID borrowerId) {
        return createTestLoanWithGroup(borrowerId, UUID.randomUUID());
    }

    private Loan createTestLoanWithGroup(UUID borrowerId, UUID groupId) {
        LoanTerms terms =
            new LoanTerms(
                Money.of(BigDecimal.valueOf(500_000)),
                BigDecimal.valueOf(5.0),
                30,
                LocalDate.now(),
                LocalDate.now().plusDays(90)
            );
        PenaltyPolicy policy = new PenaltyPolicy(Money.of(BigDecimal.valueOf(5_000)), BigDecimal.valueOf(2.0));
        return Loan.createWithTerms(borrowerId, groupId, terms, policy);
    }
}
