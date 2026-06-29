# ADR-001: Rich Domain Model Architecture

**Date:** 2026-06-29  
**Status:** Accepted  
**Context:** KobaTrust is a financial reconciliation system with complex business rules (loan ageing, interest accrual, guardrails). Anemic models lead to scattered business logic; rich domain models encapsulate logic, enforce invariants, and enable testing without infrastructure.  
**Decision:** All KobaTrust microservices will use **rich domain model** pattern with clear separation of domain, application, and infrastructure layers.

---

## Problem

Traditional layered architecture with anemic models often leads to:
- **Scattered business logic:** Complex rules spread across repositories, services, controllers
- **Hard to test:** Can't test business logic without Spring, database, HTTP infrastructure
- **Unclear invariants:** No single place that says "this is why a Loan can't exceed group limits"
- **Difficult to reason about:** Mutable entities change in unpredictable ways

Example of anti-pattern:
```java
// Anemic model: just data
public class Loan {
    public UUID id;
    public BigDecimal principal;
    public BigDecimal interestRate;
    // getters/setters only
}

// Business logic scattered in service layer
@Service
public class LoanService {
    public void accrueInterest(UUID loanId) {
        Loan loan = repo.findById(loanId);
        // ... calculate interest here, no invariant checking
        repo.save(loan);
    }
}
```

## Solution

Implement **Domain-Driven Design (DDD)** with rich domain models:

1. **Aggregate Roots:** Entities that own consistency boundaries (Loan, Transaction, Member)
2. **Value Objects:** Immutable concepts with no ID (Money, LoanTerms, InterestCalculation)
3. **Domain Services:** Stateless logic that doesn't fit in entities (LoanAgeingService, InterestCalculationService)
4. **Domain Events:** State transitions captured as events (LoanCreated, InterestAccrued)
5. **Repository Pattern:** Interfaces in domain, implementations in infrastructure; queries return aggregates, not rows

### Layering

```
API Layer (Ports)
    ↓ (DTOs, Commands)
Application Layer (Orchestration, Use Cases)
    ↓ (Domain objects)
Domain Layer (Entities, Value Objects, Services, Events)
    ↓ (Repository interfaces)
Infrastructure Layer (Persistence, Messaging, External APIs)
```

### Example: Loan Aggregate

**Domain logic lives in the Loan aggregate:**

```java
public class Loan {
    private UUID id;
    private UUID borrowerId;
    private LoanTerms terms; // Value object
    private LoanStatus status;
    private Money totalInterestDue;
    private List<DomainEvent> events = new ArrayList<>();
    
    // Factory method: enforces preconditions on creation
    public static Loan createWithTerms(UUID borrowerId, LoanTerms terms, GroupRules rules) {
        if (terms.getPrincipal().greaterThan(rules.getLoanLimit())) {
            throw new LoanLimitExceededException(borrowerId, terms.getPrincipal());
        }
        Loan loan = new Loan(borrowerId, terms);
        loan.recordEvent(new LoanCreated(loan.id, borrowerId, terms.getPrincipal()));
        return loan;
    }
    
    // Domain method: encapsulates business rule
    public void accrueInterestForCycle(InterestCycle cycle) {
        if (!status.canAccrueInterest()) {
            throw new InvalidLoanStateException("Cannot accrue on settled loan");
        }
        Money interest = terms.calculateInterest();
        totalInterestDue = totalInterestDue.add(interest);
        recordEvent(new InterestAccrued(id, borrowerId, interest, cycle));
    }
    
    public List<DomainEvent> getDomainEvents() { return new ArrayList<>(events); }
    private void recordEvent(DomainEvent e) { events.add(e); }
}

// Value object: immutable, no ID
public final class Money {
    private final BigDecimal amount;
    
    public Money add(Money other) {
        return new Money(amount.add(other.amount)); // returns new instance
    }
}

// Repository interface lives in domain/
public interface LoanRepository {
    void save(Loan loan); // includes event publishing
    Optional<Loan> findById(UUID id);
    List<Loan> findByStatus(LoanStatus status);
}
```

**Repository implementation in infrastructure:**

```java
@Repository
public class LoanRepositoryImpl implements LoanRepository {
    private final LoanJpaRepository jpaRepo;
    private final EventPublisher eventPublisher;
    
    @Override
    public void save(Loan loan) {
        jpaRepo.save(new LoanEntity(loan));
        loan.getDomainEvents().forEach(eventPublisher::publish);
    }
}
```

**Application layer orchestrates:**

```java
@Component
public class AccrueInterestUseCase {
    private final LoanRepository loanRepository;
    private final ReconciliationService reconciliationService;
    
    public void execute(AccrueInterestRequest request) {
        // Check guardrail
        reconciliationService.checkVariance(); // throws if variance unresolved
        
        // Retrieve aggregate
        Loan loan = loanRepository.findById(request.loanId)
            .orElseThrow(LoanNotFoundException::new);
        
        // Domain logic (side-effect free)
        loan.accrueInterestForCycle(request.cycle);
        
        // Persist with events
        loanRepository.save(loan);
    }
}
```

## Benefits

1. **Encapsulation:** Business rules enforced at aggregate boundary; no way to create invalid Loan
2. **Testability:** Domain logic tested without Spring, database, HTTP infrastructure
3. **Clarity:** Single place to understand "how does interest accrual work?"
4. **Event-driven:** Aggregates emit events; Tier 2 services react asynchronously
5. **Maintainability:** Changes to business rules localized to domain layer

## Testing Strategy

```
Domain Unit Tests (no Spring, no DB):
    ✓ Loan.accrueInterestForCycle() increases totalInterestDue
    ✓ Loan.createWithTerms() rejects limit-exceeding principal
    ✓ Money is immutable

Integration Tests (R2DBC + Testcontainers):
    ✓ LoanRepository.save() persists and publishes events
    ✓ Multiple concurrent Loans don't interfere

Use Case Tests (@SpringBootTest):
    ✓ AccrueInterestUseCase checks variance guardrail
    ✓ AccrueInterestUseCase publishes domain events
```

## Risks & Mitigations

| Risk | Mitigation |
|------|-----------|
| Complexity overhead | Start with small aggregates (Loan, Transaction); resist urge to model everything in one aggregate |
| N+1 queries | Repository predefined queries (findByStatus, findByMemberId); no ad-hoc row queries |
| Event handling bugs | Tier 2 services are read-only denormalized views; can rebuild from event history anytime |
| Over-engineering | YAGNI: only model what the spec requires; no speculative abstractions |

## References

- Eric Evans, *Domain-Driven Design* (2003)
- Vaughn Vernon, *Implementing Domain-Driven Design* (2013)
- DDD patterns: https://martinfowler.com/bliki/DomainDrivenDesign.html

---

**See Also:**
- `/docs/domain-models/` — Per-service domain model documentation
- `CLAUDE.md` — Implementation patterns and testing strategy
