# KobaTrust Domain Models Guide

**Purpose:** Define the rich domain model for each KobaTrust microservice, including aggregates, value objects, services, and repositories.

**Status:** Phase 1 — Architecture & Design (reference for implementation)

---

## Table of Contents

1. [identity-group-service](#identity-group-service)
2. [ledger-service](#ledger-service)
3. [loan-service](#loan-service)
4. [reconciliation-service](#reconciliation-service)
5. [analytics-service (Tier 2)](#analytics-service-tier-2)
6. [Shared Value Objects](#shared-value-objects)

---

## identity-group-service

**Purpose:** Manage members, groups, roles, and group rules.

### Aggregates

#### Member Aggregate
```
Root: Member (UUID id, name, email, phone, status, created_at)
├── Email (value object, unique)
├── MemberStatus (ACTIVE, SUSPENDED)
└── DomainEvents: MemberCreated, MemberSuspended, MemberReactivated
```

**Invariants:**
- Email is unique per group
- Member status can only transition: ACTIVE ↔ SUSPENDED
- Cannot suspend TREASURER without successor

**Factory:**
```java
public static Member createWithEmail(String name, Email email, GroupId groupId) {
    if (email.isEmpty()) throw new InvalidEmailException();
    Member member = new Member(groupId, name, email);
    member.recordEvent(new MemberCreated(member.id, name, email));
    return member;
}
```

#### Group Aggregate
```
Root: Group (UUID id, name, contribution_amount, interest_rate_percent, cycle_days, penalty_percent_per_cycle)
├── ContributionAmount (value object)
├── InterestRate (value object, % per cycle)
├── CycleDays (value object, days per interest cycle)
├── PenaltyPolicy (value object)
├── GroupRules (value object, encapsulates all rules)
└── DomainEvents: GroupCreated, RulesUpdated
```

**Invariants:**
- Contribution amount > 0
- Interest rate is 0..100%
- Cycle days > 0 and ≤ 365
- Group name is unique

**Factory:**
```java
public static Group createWithRules(
    String name,
    ContributionAmount contribution,
    GroupRules rules
) {
    if (name.isBlank()) throw new InvalidGroupNameException();
    Group group = new Group(name, contribution, rules);
    group.recordEvent(new GroupCreated(group.id, name, rules));
    return group;
}
```

#### GroupRole Aggregate
```
Root: GroupRole (UUID id, group_id, member_id, role, granted_at, granted_by)
├── Role (TREASURER, MEMBER, ADMIN)
└── DomainEvents: RoleGranted, RoleRevoked
```

**Invariants:**
- Only TREASURER and ADMIN can grant roles
- Group must have at least one TREASURER
- MEMBER cannot be elevated to ADMIN (only direct assignment)

### Value Objects

```java
// Email
public final class Email {
    private final String value;
    public Email(String value) {
        if (!value.matches(RFC5322_PATTERN)) {
            throw new InvalidEmailException(value);
        }
        this.value = value;
    }
}

// MemberStatus
public enum MemberStatus {
    ACTIVE,
    SUSPENDED;
}

// Role
public enum Role {
    TREASURER,  // Can create loans, reconcile, approve overrides
    MEMBER,     // Can request loans, view own balance
    ADMIN       // Full access, group management
}

// ContributionAmount
public final class ContributionAmount extends Money {
    private final Money amount;
    public ContributionAmount(BigDecimal value) {
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidContributionAmountException(value);
        }
        this.amount = new Money(value);
    }
}

// GroupRules
public final class GroupRules {
    private final ContributionAmount contribution;
    private final InterestRate rate;
    private final CycleDays cycleDays;
    private final PenaltyPolicy penaltyPolicy;
    
    public Money getLoanLimit() {
        return contribution.multiply(BigDecimal.valueOf(10)); // 10x contribution
    }
}
```

### Domain Services

```java
// Stateless service: validates role permissions
public class RolePermissionService {
    public boolean canGrantRole(Member grantor, Role roleToGrant) {
        if (grantor.getRole() == Role.MEMBER) return false;
        if (grantor.getRole() == Role.TREASURER) {
            return roleToGrant == Role.MEMBER; // TREASURER can't grant ADMIN
        }
        return true; // ADMIN can grant any
    }
}

// Stateless service: enforces group structure
public class GroupStructureService {
    public void validateMinimumTreasurers(Group group, Member memberToRemove) {
        if (memberToRemove.getRole() != Role.TREASURER) return;
        
        int treasurerCount = group.getTreasurerCount();
        if (treasurerCount == 1) {
            throw new CannotRemoveLastTreasurerException(group.id);
        }
    }
}
```

### Repositories

```java
// Domain interface
public interface MemberRepository {
    void save(Member member);
    Optional<Member> findById(UUID id);
    Optional<Member> findByEmail(Email email);
    List<Member> findByGroupId(GroupId groupId);
    List<Member> findByStatus(GroupId groupId, MemberStatus status);
}

public interface GroupRepository {
    void save(Group group);
    Optional<Group> findById(UUID id);
    Optional<Group> findByName(String name);
    List<Group> findAllActive();
}

public interface GroupRoleRepository {
    void save(GroupRole role);
    Optional<GroupRole> findByMemberAndGroup(UUID memberId, UUID groupId);
    List<GroupRole> findByGroupId(UUID groupId);
    List<GroupRole> findByRole(Role role);
}
```

---

## ledger-service

**Purpose:** Transaction journal (system of record); compute running balance.

### Aggregates

#### Transaction Aggregate
```
Root: Transaction (UUID id, group_id, member_id, type, amount, posted_at)
├── TransactionType (CONTRIBUTION, LOAN_DISBURSEMENT, REPAYMENT, INTEREST_ACCRUAL, PENALTY_ACCRUAL, RECONCILIATION_ADJ)
├── Money (value object, the amount)
├── TransactionStatus (PENDING, POSTED, REVERSED)
└── DomainEvents: TransactionPosted, TransactionReversed
```

**Invariants:**
- Amount > 0
- Member must exist in identity-group-service
- Cannot reverse already-reversed transaction
- Transaction is immutable once posted (reversals create new transactions)

**Factory:**
```java
public static Transaction createContribution(
    GroupId groupId,
    MemberId memberId,
    Money amount,
    LocalDateTime postedAt
) {
    if (amount.isNegativeOrZero()) {
        throw new InvalidTransactionAmountException(amount);
    }
    Transaction txn = new Transaction(
        groupId, memberId, TransactionType.CONTRIBUTION, amount, postedAt
    );
    txn.recordEvent(new TransactionPosted(txn.id, groupId, memberId, amount, txn.type));
    return txn;
}

// Overloaded for each transaction type
public static Transaction createLoanDisbursement(...) { /* ... */ }
public static Transaction createRepayment(...) { /* ... */ }
```

#### RunningBalance Aggregate
```
Root: RunningBalance (UUID id, group_id, as_of_date)
├── pool_balance: Money (computed from transactions sum)
├── total_contributions: Money
├── total_loans_disbursed: Money
├── total_repayments: Money
├── total_interest_accrued: Money
├── total_penalties_accrued: Money
└── computed_at: Timestamp
```

**Invariants:**
- RunningBalance is a computed view, not a source of truth
- Updated by database trigger on transaction insert (via ledger-service)
- One unique RunningBalance per (group_id, as_of_date)

**Computed View** (not a transaction-generating aggregate; read-only in domain logic):
```java
public class RunningBalance {
    public Money getPoolBalance() { /* calculated, immutable */ }
    public boolean wouldGoNegativeAfterDebit(Money amount) {
        return getPoolBalance().subtract(amount).isNegative();
    }
}
```

### Value Objects

```java
// TransactionType
public enum TransactionType {
    CONTRIBUTION,          // Member contributes to pool
    LOAN_DISBURSEMENT,     // Pool disbursed to member (decreases pool)
    REPAYMENT,             // Member repays loan (increases pool)
    INTEREST_ACCRUAL,      // Interest accrued on loan (increases member's debt)
    PENALTY_ACCRUAL,       // Penalty accrued on overdue loan (increases member's debt)
    RECONCILIATION_ADJ     // Manual variance adjustment (TREASURER only)
}

// TransactionStatus
public enum TransactionStatus {
    PENDING,   // Not yet posted to ledger
    POSTED,    // Confirmed in ledger
    REVERSED   // Reversed (only admin, audit logged)
}

// All transactions use shared Money value object
```

### Domain Services

```java
// Stateless: computes balance at any point in time
public class BalanceCalculationService {
    public Money calculateBalanceAsOf(List<Transaction> transactions, LocalDate asOfDate) {
        return transactions.stream()
            .filter(t -> t.getPostedAt().toLocalDate().compareTo(asOfDate) <= 0)
            .map(t -> t.getAmount().multipliedBy(t.getType().getSignum()))
            .reduce(Money.ZERO, Money::add);
    }
}

// Stateless: enforces transaction rules
public class TransactionValidationService {
    public void validateTransaction(Transaction txn, GroupRules rules) {
        if (txn.getType() == TransactionType.RECONCILIATION_ADJ) {
            // Only TREASURER can post reconciliation adjustments
            // (checked in application layer, not domain layer)
        }
        // Other validations...
    }
}
```

### Repositories

```java
// Domain interface
public interface TransactionRepository {
    void save(Transaction transaction);
    Optional<Transaction> findById(UUID id);
    List<Transaction> findByGroupId(GroupId groupId);
    List<Transaction> findByGroupIdAndMemberId(GroupId groupId, UUID memberId);
    List<Transaction> findByGroupIdAndType(GroupId groupId, TransactionType type);
    List<Transaction> findByGroupIdAsOf(GroupId groupId, LocalDate asOfDate);
}

public interface RunningBalanceRepository {
    void save(RunningBalance balance);
    Optional<RunningBalance> findLatestByGroupId(GroupId groupId);
    Optional<RunningBalance> findByGroupIdAndDate(GroupId groupId, LocalDate asOfDate);
    // Note: RunningBalance is primarily updated by database trigger, not domain logic
}
```

---

## loan-service

**Purpose:** Loan register, interest accrual, ageing, penalties.

### Aggregates

#### Loan Aggregate (Complex)
```
Root: Loan (UUID id, borrower_id, principal, interest_rate, disbursement_date, end_date, status)
├── LoanTerms (value object: principal, rate, cycle_days, datesemb_date, end_date)
├── LoanStatus (ACTIVE, OVERDUE, SETTLED, DEFAULTED)
├── totalInterestDue: Money
├── totalInterestPaid: Money
├── totalPenaltiesDue: Money
├── totalPenaltiesPaid: Money
├── daysOverdue: int (computed nightly)
├── InterestAccruals (entity collection, mutable within aggregate)
├── Repayments (entity collection, mutable within aggregate)
└── DomainEvents: LoanCreated, InterestAccrued, PenaltyAccrued, LoanStatusChanged, LoanSettled
```

**Invariants:**
- Principal > 0
- Principal ≤ group.getLoanLimit()
- Interest rate is group's configured rate (5%/month)
- Cycle days is group's configured cycle (30)
- disbursement_date ≤ end_date
- Cannot settle until all interest & penalties paid
- Interest accrues only if Loan is ACTIVE (no interest on OVERDUE, SETTLED, DEFAULTED)

**Factory:**
```java
public static Loan createWithTerms(
    UUID borrowerId,
    GroupId groupId,
    LoanTerms terms,
    GroupRules groupRules
) {
    // Validate against group loan limit
    if (terms.getPrincipal().greaterThan(groupRules.getLoanLimit())) {
        throw new LoanPrincipalExceedsLimitException(borrowerId, terms.getPrincipal());
    }
    
    // Validate rate matches group (not configurable per loan)
    if (!terms.getInterestRate().equals(groupRules.getInterestRate())) {
        throw new LoanRateMismatchException(terms.getInterestRate(), groupRules.getInterestRate());
    }
    
    Loan loan = new Loan(borrowerId, groupId, terms);
    loan.recordEvent(new LoanCreated(
        loan.id, borrowerId, terms.getPrincipal(), terms.getInterestRate(), terms.getDisbursementDate()
    ));
    return loan;
}
```

**Domain Methods:**

```java
public void accrueInterestForCycle(InterestCycle cycle) {
    if (this.status != LoanStatus.ACTIVE) {
        throw new InvalidLoanStateException("Cannot accrue interest on " + status);
    }
    
    Money cycleInterest = terms.calculateInterestForCycle();
    this.totalInterestDue = totalInterestDue.add(cycleInterest);
    
    InterestAccrual accrual = new InterestAccrual(
        cycle.getStartDate(), cycle.getEndDate(), cycleInterest
    );
    this.interestAccruals.add(accrual);
    
    recordEvent(new InterestAccrued(
        id, borrowerId, cycleInterest, cycle.getStartDate(), cycle.getEndDate()
    ));
}

public void recordRepayment(Money amount, LocalDate repaidAt) {
    if (this.status == LoanStatus.DEFAULTED) {
        throw new InvalidLoanStateException("Cannot repay defaulted loan");
    }
    if (amount.isNegativeOrZero()) {
        throw new InvalidRepaymentAmountException(amount);
    }
    
    // Prioritize interest + penalties over principal
    Money remainingAmount = amount;
    Money interestPaid = Money.ZERO;
    Money penaltyPaid = Money.ZERO;
    
    if (totalInterestDue.greaterThan(Money.ZERO)) {
        interestPaid = Money.min(remainingAmount, totalInterestDue);
        totalInterestPaid = totalInterestPaid.add(interestPaid);
        totalInterestDue = totalInterestDue.subtract(interestPaid);
        remainingAmount = remainingAmount.subtract(interestPaid);
    }
    
    if (remainingAmount.greaterThan(Money.ZERO) && totalPenaltiesDue.greaterThan(Money.ZERO)) {
        penaltyPaid = Money.min(remainingAmount, totalPenaltiesDue);
        totalPenaltiesPaid = totalPenaltiesPaid.add(penaltyPaid);
        totalPenaltiesDue = totalPenaltiesDue.subtract(penaltyPaid);
        remainingAmount = remainingAmount.subtract(penaltyPaid);
    }
    
    // Remainder goes to principal
    Money principalPaid = remainingAmount;
    
    Repayment repayment = new Repayment(repaidAt, interestPaid, penaltyPaid, principalPaid);
    this.repayments.add(repayment);
    
    recordEvent(new RepaymentRecorded(id, borrowerId, amount, repaidAt));
}

public void markOverdue(LocalDate asOf) {
    if (this.status != LoanStatus.ACTIVE) {
        throw new InvalidLoanStateException("Only ACTIVE loans can become OVERDUE");
    }
    if (asOf.isBefore(terms.getEndDate())) {
        throw new InvalidLoanStateException("Loan is not yet overdue");
    }
    
    this.status = LoanStatus.OVERDUE;
    this.daysOverdue = Math.toIntExact(ChronoUnit.DAYS.between(terms.getEndDate(), asOf));
    
    recordEvent(new LoanStatusChanged(id, borrowerId, LoanStatus.ACTIVE, LoanStatus.OVERDUE, asOf));
}

public void accruePenalty(Money penaltyAmount, LocalDate asOf) {
    if (this.status != LoanStatus.OVERDUE) {
        throw new InvalidLoanStateException("Penalties only accrue on OVERDUE loans");
    }
    
    this.totalPenaltiesDue = totalPenaltiesDue.add(penaltyAmount);
    
    recordEvent(new PenaltyAccrued(id, borrowerId, penaltyAmount, asOf));
}

public void settle() {
    if (!totalInterestDue.isZero() || !totalPenaltiesDue.isZero()) {
        throw new InvalidLoanStateException("Cannot settle with unpaid interest or penalties");
    }
    
    this.status = LoanStatus.SETTLED;
    
    recordEvent(new LoanSettled(id, borrowerId, LocalDate.now()));
}
```

### Value Objects

```java
// LoanTerms: encapsulates all contract terms
public final class LoanTerms {
    private final Money principal;
    private final InterestRate rate;     // Usually 5%/month
    private final CycleDays cycleDays;   // Usually 30
    private final LocalDate disbursementDate;
    private final LocalDate endDate;
    
    public Money calculateInterestForCycle() {
        return principal.multiply(rate.asDecimal().divide(BigDecimal.valueOf(100)));
    }
    
    public int daysOverdue(LocalDate asOf) {
        if (asOf.isBefore(endDate)) return 0;
        return Math.toIntExact(ChronoUnit.DAYS.between(endDate, asOf));
    }
    
    public boolean isOverdue(LocalDate asOf) {
        return asOf.isAfter(endDate);
    }
}

// LoanStatus
public enum LoanStatus {
    ACTIVE,      // Normal; interest accrues
    OVERDUE,     // Past end date; penalties accrue
    SETTLED,     // Fully repaid
    DEFAULTED    // Unrecoverable; no further changes
}

// InterestRate
public final class InterestRate {
    private final BigDecimal percent;
    
    public InterestRate(BigDecimal value) {
        if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new InvalidInterestRateException(value);
        }
        this.percent = value;
    }
    
    public BigDecimal asDecimal() { return percent; }
}

// PenaltyPolicy
public final class PenaltyPolicy {
    private final BigDecimal percentPerCycle;
    private final boolean isWaivable;
    
    public Money calculatePenalty(Money principal) {
        return principal.multiply(percentPerCycle.divide(BigDecimal.valueOf(100)));
    }
}
```

### Domain Services

```java
// Background job service: marks loans overdue nightly
public class LoanAgeingService {
    public void markOverdueLoans(GroupId groupId, LocalDate asOf) {
        List<Loan> activeLoans = loanRepository.findByStatus(groupId, LoanStatus.ACTIVE);
        activeLoans.stream()
            .filter(loan -> loan.getTerms().isOverdue(asOf))
            .forEach(loan -> {
                loan.markOverdue(asOf);
                loanRepository.save(loan);
            });
    }
}

// Cycle-based accrual service
public class InterestAccrualService {
    public void accrueInterestForCycle(GroupId groupId, InterestCycle cycle) {
        List<Loan> activeLoans = loanRepository.findByStatus(groupId, LoanStatus.ACTIVE);
        activeLoans.forEach(loan -> {
            loan.accrueInterestForCycle(cycle);
            loanRepository.save(loan);
        });
    }
}

// Penalty accrual service
public class PenaltyAccrualService {
    public void accruePenalties(GroupId groupId, LocalDate asOf) {
        List<Loan> overdueLoans = loanRepository.findByStatus(groupId, LoanStatus.OVERDUE);
        overdueLoans.forEach(loan -> {
            Money penalty = groupRules.getPenaltyPolicy().calculatePenalty(loan.getPrincipal());
            loan.accruePenalty(penalty, asOf);
            loanRepository.save(loan);
        });
    }
}
```

### Repositories

```java
// Domain interface
public interface LoanRepository {
    void save(Loan loan);
    Optional<Loan> findById(UUID id);
    List<Loan> findByBorrowerId(UUID borrowerId);
    List<Loan> findByStatus(GroupId groupId, LoanStatus status);
    List<Loan> findOverdueLoansByGroupId(GroupId groupId);
    List<Loan> findByGroupId(GroupId groupId);
}

public interface InterestAccrualRepository {
    void save(InterestAccrual accrual);
    List<InterestAccrual> findByLoanId(UUID loanId);
}
```

---

## reconciliation-service

**Purpose:** Enforce reconciliation and negative-pool guardrails.

### Aggregates

#### ReconciliationCycle Aggregate
```
Root: ReconciliationCycle (UUID id, group_id, m_koba_balance, book_balance, variance, status)
├── Money (m_koba_balance, book_balance, variance)
├── ReconciliationStatus (UNRESOLVED, RESOLVED, OVERRIDDEN)
├── resolved_at: Timestamp
├── resolved_by: UUID
├── ApprovedOverrides (entity collection)
└── DomainEvents: VarianceComputed, VarianceResolved, OverrideApproved
```

**Invariants:**
- Variance = book_balance - m_koba_balance (always calculated correctly)
- Status transitions: UNRESOLVED → RESOLVED (or OVERRIDDEN)
- Cannot resolve until variance = 0 (or override approved)
- All overrides require TREASURER approval + audit log

**Factory:**
```java
public static ReconciliationCycle createWithBalances(
    GroupId groupId,
    Money bookBalance,
    Money mKobaBalance
) {
    ReconciliationCycle cycle = new ReconciliationCycle(groupId, bookBalance, mKobaBalance);
    Money variance = bookBalance.subtract(mKobaBalance);
    
    ReconciliationStatus status = variance.isZero()
        ? ReconciliationStatus.RESOLVED
        : ReconciliationStatus.UNRESOLVED;
    
    cycle.setStatus(status);
    cycle.recordEvent(new VarianceComputed(cycle.id, groupId, variance, status));
    
    return cycle;
}
```

**Domain Methods:**

```java
public void resolve(Money resolvedVariance, UUID resolverIdwho, String reason) {
    if (!resolvedVariance.isZero()) {
        throw new InvalidReconciliationStateException("Can only resolve to zero variance");
    }
    
    this.status = ReconciliationStatus.RESOLVED;
    this.resolved_at = LocalDateTime.now();
    this.resolved_by = resolverId;
    
    recordEvent(new VarianceResolved(id, groupId, reason, resolvedVariance));
}

public void approveOverride(ApprovedOverride override) {
    if (status == ReconciliationStatus.RESOLVED) {
        throw new InvalidReconciliationStateException("Cannot approve override on resolved cycle");
    }
    
    if (!override.getApproverRole().equals(Role.TREASURER)) {
        throw new UnauthorizedOverrideException("Only TREASURER can approve overrides");
    }
    
    this.overrides.add(override);
    this.status = ReconciliationStatus.OVERRIDDEN;
    
    recordEvent(new OverrideApproved(id, groupId, override.getReason(), override.getAmount()));
}
```

#### ApprovedOverride Entity
```
Entity: ApprovedOverride (within ReconciliationCycle)
├── id: UUID
├── type: OverrideType (NEGATIVE_POOL_DISBURSEMENT, VARIANCE_WAIVER)
├── approver_id: UUID
├── reason: String
├── transaction_id: UUID (optional, if override is for specific transaction)
├── approved_at: Timestamp
└── DomainEvents: (emitted by parent aggregate)
```

### Value Objects

```java
// ReconciliationStatus
public enum ReconciliationStatus {
    UNRESOLVED,   // Variance ≠ 0, writes blocked
    RESOLVED,     // Variance = 0, writes allowed
    OVERRIDDEN    // Variance ≠ 0 but TREASURER approved override
}

// OverrideType
public enum OverrideType {
    NEGATIVE_POOL_DISBURSEMENT,  // Allow loan/repayment that would go negative
    VARIANCE_WAIVER              // Acknowledge unresolved variance for this cycle
}
```

### Domain Services

```java
// Guardrail enforcement service (called by other services)
public class ReconciliationGuardrailService {
    public void checkVarianceBlocks(GroupId groupId) {
        ReconciliationCycle current = cycleRepository.findLatestByGroupId(groupId)
            .orElseThrow(() -> new NoReconciliationCycleException(groupId));
        
        if (current.getStatus() == ReconciliationStatus.UNRESOLVED) {
            throw new VarianceUnresolvedException(groupId, current.getVariance());
        }
    }
    
    public void checkNegativePoolBlocks(GroupId groupId, Money projectedBalance) {
        if (projectedBalance.isNegative()) {
            // Check if override exists for this group
            ReconciliationCycle current = cycleRepository.findLatestByGroupId(groupId)
                .orElseThrow();
            
            if (!current.hasApprovedOverride(OverrideType.NEGATIVE_POOL_DISBURSEMENT)) {
                throw new NegativePoolDisallowedException(projectedBalance);
            }
        }
    }
}
```

### Repositories

```java
// Domain interface
public interface ReconciliationCycleRepository {
    void save(ReconciliationCycle cycle);
    Optional<ReconciliationCycle> findById(UUID id);
    Optional<ReconciliationCycle> findLatestByGroupId(GroupId groupId);
    List<ReconciliationCycle> findByGroupId(GroupId groupId);
    List<ReconciliationCycle> findByStatus(GroupId groupId, ReconciliationStatus status);
}

public interface ApprovedOverrideRepository {
    void save(ApprovedOverride override);
    List<ApprovedOverride> findByCycleId(UUID cycleId);
    List<ApprovedOverride> findByTransactionId(UUID transactionId);
}
```

---

## analytics-service (Tier 2)

**Purpose:** Async read service; compute dashboards, reports, per-member summaries.

### Note on Tier 2

Analytics is a **Tier 2 (eventually consistent)** service. Unlike Tier 1 (synchronous, ACID), Tier 2:
- Consumes domain events from Tier 1 services
- Maintains denormalized read-only views
- Can be rebuilt anytime from event history
- Not part of critical path; deltas are acceptable

### Denormalized Read Models (Not Rich Aggregates)

```
PerMemberSummary (denormalized view, not an aggregate)
├── member_id: UUID
├── group_id: UUID
├── total_contributions: Money
├── total_loans_requested: Money
├── total_loans_disbursed: Money
├── total_loans_outstanding: Money
├── total_repayments: Money
├── total_interest_due: Money
├── total_interest_paid: Money
├── total_penalties_due: Money
├── last_updated: Timestamp
```

**These are computed from events, not mutable domain objects.**

### Event Consumers

```java
// Consumer: ListenTo TransactionPosted from ledger-service
@EventListener
public void onTransactionPosted(TransactionPosted event) {
    // Update PerMemberSummary.total_contributions, etc.
    PerMemberSummary summary = summaryRepository.findByMemberId(event.getMemberId());
    summary.addTransaction(event.getAmount(), event.getType());
    summaryRepository.save(summary); // NOT an aggregate; just update
}

// Consumer: ListenTo LoanStatusChanged from loan-service
@EventListener
public void onLoanStatusChanged(LoanStatusChanged event) {
    // Update ArrearsDashboard, AgeingReport
    if (event.getNewStatus() == LoanStatus.OVERDUE) {
        arrearsDashboard.addOverdueLoan(event.getLoanId(), event.getBorrowerId());
    }
}

// Consumer: ListenTo InterestAccrued, PenaltyAccrued from loan-service
@EventListener
public void onInterestAccrued(InterestAccrued event) {
    // Update per-member interest tracking
    PerMemberSummary summary = summaryRepository.findByMemberId(event.getBorrowerId());
    summary.addInterestDue(event.getAmount());
    summaryRepository.save(summary);
}
```

### No Repositories in Domain

Tier 2 services don't have domain repositories; they have read model repositories:

```java
// Read model repositories (NOT domain repositories)
public interface PerMemberSummaryReadModel {
    Optional<PerMemberSummary> findByMemberId(UUID memberId);
    List<PerMemberSummary> findByGroupId(GroupId groupId);
}

public interface ArrearsDashboardReadModel {
    Optional<ArrearsDashboard> findByGroupId(GroupId groupId);
}

public interface LoanAgeingReportReadModel {
    Optional<LoanAgeingReport> findByGroupId(GroupId groupId);
}
```

---

## Shared Value Objects

These value objects are used across multiple services; define them in a shared module.

```java
// core/value-objects/Money.java
public final class Money {
    private final BigDecimal amount;
    private static final Currency TZS = Currency.getInstance("TZS");
    
    public Money(BigDecimal amount) {
        if (amount == null) throw new NullPointerException("Amount cannot be null");
        this.amount = amount.setScale(2, RoundingMode.HALF_UP);
    }
    
    public static Money of(long cents) {
        return new Money(BigDecimal.valueOf(cents).divide(BigDecimal.valueOf(100)));
    }
    
    public static Money ZERO = new Money(BigDecimal.ZERO);
    
    public Money add(Money other) {
        return new Money(amount.add(other.amount));
    }
    
    public Money subtract(Money other) {
        return new Money(amount.subtract(other.amount));
    }
    
    public Money multiply(BigDecimal factor) {
        return new Money(amount.multiply(factor));
    }
    
    public boolean isNegative() { return amount.compareTo(BigDecimal.ZERO) < 0; }
    public boolean isZero() { return amount.compareTo(BigDecimal.ZERO) == 0; }
    public boolean isPositive() { return amount.compareTo(BigDecimal.ZERO) > 0; }
    public boolean greaterThan(Money other) { return amount.compareTo(other.amount) > 0; }
    
    @Override
    public String toString() { return "TZS " + amount; }
}

// core/value-objects/GroupId.java
public final class GroupId {
    private final UUID value;
    public GroupId(UUID value) {
        this.value = Objects.requireNonNull(value);
    }
    public UUID asUuid() { return value; }
}

// core/events/DomainEvent.java
public abstract class DomainEvent {
    private final UUID id = UUID.randomUUID();
    private final LocalDateTime occurredAt = LocalDateTime.now();
    
    public UUID getId() { return id; }
    public LocalDateTime getOccurredAt() { return occurredAt; }
}
```

---

## Summary: Domain Model by Layer

| Layer | Pattern | Examples |
|-------|---------|----------|
| **Domain** | Aggregates, Value Objects, Services, Events, Repository Interfaces | Loan, Money, InterestCalculation, LoanAgeingService, LoanCreated, LoanRepository |
| **Application** | Use Cases, Orchestration, Guardrail Checks | AccrueInterestUseCase, TransactionPostingUseCase |
| **Infrastructure** | Repository Implementations, Event Publishers, R2DBC Adapters | LoanRepositoryImpl, EventPublisherKafka, LoanEntity |
| **API** | Controllers, DTOs, OpenAPI | LoanController, CreateLoanRequest, LoanResponse |

---

**See Also:**
- `CLAUDE.md` — Implementation patterns, testing strategy
- `ADR-001-rich-domain-model.md` — Decision rationale
- Individual service READMEs (per service in Phase 1, 2)
