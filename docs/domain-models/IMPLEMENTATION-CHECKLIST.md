# Rich Domain Model Implementation Checklist

**Use this checklist when implementing a new service or adding features to an existing service.**

---

## Phase: Design (Before coding)

- [ ] **Identify Aggregates**
  - [ ] Which entities are roots (own consistency boundaries)?
  - [ ] What entities/value objects belong within each aggregate?
  - [ ] What are the invariants for each aggregate?
  - [ ] Document aggregate diagram in service README

- [ ] **Identify Value Objects**
  - [ ] Which concepts are immutable (Money, LoanTerms, etc.)?
  - [ ] Which are shared across services (put in `core/value-objects/`)?
  - [ ] Which are service-specific (put in service's `domain/value/`)?

- [ ] **Design Domain Services**
  - [ ] What logic doesn't fit in a single entity?
  - [ ] Are there business rules that coordinate multiple aggregates?
  - [ ] Are there background jobs or scheduled tasks?

- [ ] **Plan Domain Events**
  - [ ] What state changes should trigger events?
  - [ ] Who should consume each event (Tier 1 → Tier 2, or other services)?
  - [ ] Create event classes in `domain/event/`

- [ ] **Define Repositories**
  - [ ] What queries does the application need?
  - [ ] Define repository interface in `domain/repository/` (methods only)
  - [ ] List predefined query methods (findByStatus, findByMemberId, etc.)

---

## Phase: Aggregate Implementation

### Entity & Value Object Structure

- [ ] **Create Value Objects** (immutable, no ID)
  - [ ] Each value object in its own file
  - [ ] Constructor validates invariants (throw exceptions for invalid states)
  - [ ] Implement `equals()`, `hashCode()`, `toString()`
  - [ ] Operations return new instances (e.g., `Money.add()` returns new Money)
  - [ ] Example: `Money`, `LoanTerms`, `InterestRate`

- [ ] **Create Aggregate Root**
  - [ ] Mutable entity with UUID id
  - [ ] Private fields (no getters that allow mutation)
  - [ ] Private constructor
  - [ ] Factory method(s) that enforce invariants
  - [ ] Example: `public static Loan createWithTerms(...) { /* validate, create */ }`

- [ ] **Enforce Invariants in Aggregate**
  - [ ] Methods throw exceptions if invariant would be violated
  - [ ] Example: `accrueInterestForCycle()` throws if Loan is SETTLED
  - [ ] No way to create invalid state (private constructor + factory)

- [ ] **Add Domain Events**
  - [ ] `private List<DomainEvent> domainEvents = new ArrayList<>();`
  - [ ] `private void recordEvent(DomainEvent event) { domainEvents.add(event); }`
  - [ ] `public List<DomainEvent> getDomainEvents() { return new ArrayList<>(domainEvents); }`
  - [ ] Emit events after state changes: `recordEvent(new LoanCreated(...))`

### Domain Services

- [ ] **Create Stateless Domain Services** (if needed)
  - [ ] No mutable state
  - [ ] Public methods take domain objects, return domain objects
  - [ ] Example: `LoanAgeingService.markOverdueLoans(List<Loan>)`
  - [ ] Coordinate logic that spans multiple aggregates

### Repository Interfaces

- [ ] **Define Repository Interface** (in `domain/repository/`)
  - [ ] `void save(T aggregate)` — persists aggregate + publishes events
  - [ ] `Optional<T> findById(UUID id)`
  - [ ] Predefined queries by business criteria: `findByStatus`, `findByMemberId`, etc.
  - [ ] No ad-hoc row queries (use infrastructure layer if needed)

---

## Phase: Infrastructure (Persistence)

### Repository Implementation

- [ ] **Create Repository Implementation** (in `infrastructure/persistence/`)
  - [ ] Implements domain repository interface
  - [ ] Uses R2DBC or Spring Data (behind adapter)
  - [ ] Inject `EventPublisher` to publish domain events

- [ ] **Create Database Entity Adapter**
  - [ ] Separate from domain aggregate (e.g., `LoanEntity`)
  - [ ] R2DBC mapping: `@Table`, `@Id`, `@Column`
  - [ ] Method: `LoanEntity toDomain()` — reconstruct aggregate from rows
  - [ ] Method: `static LoanEntity fromDomain(Loan loan)` — convert aggregate to entity

- [ ] **Implement Event Publishing**
  - [ ] Repository's `save()` method calls `eventPublisher.publish(event)` for each event
  - [ ] Events go to message broker (Kafka, RabbitMQ) for Tier 2 consumers
  - [ ] Publish happens AFTER database commit (transactional)

### Database Schema

- [ ] **Create Flyway Migration** (in `deploy/sql/migrations/`)
  - [ ] Tables reflect aggregate structure (one root table + child tables if needed)
  - [ ] NOT normalized to 3NF; follows aggregate boundaries
  - [ ] Example: `loans` table (root), `loan_interest_accruals` (child)
  - [ ] Constraints: PK, FK, UNIQUE, CHECK, NOT NULL
  - [ ] Use `DECIMAL(15,2)` for Money (never FLOAT)

---

## Phase: Application Layer

### Use Cases

- [ ] **Create Use Case Class** (in `application/usecase/`)
  - [ ] Orchestrates domain logic
  - [ ] Calls `ReconciliationGuardrailService` to check variance/negative pool
  - [ ] Retrieves aggregates from repository
  - [ ] Calls domain methods
  - [ ] Saves aggregates via repository (triggers event publishing)

- [ ] **Use Case Structure**
  ```java
  @Component
  public class AccrueInterestUseCase {
      public void execute(AccrueInterestRequest request) {
          // 1. Check guardrails
          reconciliationService.checkVarianceBlocks(...);
          
          // 2. Retrieve aggregate
          Loan loan = loanRepository.findById(request.loanId)
              .orElseThrow(LoanNotFoundException::new);
          
          // 3. Call domain method
          loan.accrueInterestForCycle(request.cycle);
          
          // 4. Save (publishes events)
          loanRepository.save(loan);
      }
  }
  ```

---

## Phase: API Layer

### Controllers & DTOs

- [ ] **Create Request DTO** (in `api/dto/request/`)
  - [ ] Separate from domain aggregate
  - [ ] Use primitive types or simple objects (String, BigDecimal, LocalDate)
  - [ ] Example: `CreateLoanRequest { borrowerId: UUID, principal: BigDecimal, ... }`

- [ ] **Create Response DTO** (in `api/dto/response/`)
  - [ ] Separate from domain aggregate
  - [ ] Flatten nested objects for client consumption
  - [ ] Example: `LoanResponse { id, borrowerId, principal, status, ... }`

- [ ] **Create Controller** (in `api/controller/`)
  - [ ] `@RestController`, `@RequestMapping("/loans")`
  - [ ] Methods inject use cases
  - [ ] Map request DTO → use case input
  - [ ] Example: `@PostMapping public void createLoan(@RequestBody CreateLoanRequest req)`

- [ ] **Add OpenAPI / Swagger**
  - [ ] `@Operation`, `@ApiResponse`, `@ApiParam`
  - [ ] Endpoint descriptions, parameter docs
  - [ ] Success/error response schemas

---

## Phase: Testing

### Unit Tests (Domain Logic, No Spring)

- [ ] **Create Domain Unit Tests** (in `src/test/java/.../domain/`)
  - [ ] Test aggregate invariants
  - [ ] Test value object immutability
  - [ ] Test factory methods validate preconditions
  - [ ] NO Spring, NO @SpringBootTest, NO database
  - [ ] Filename: `*Test.java` (e.g., `LoanTest.java`)

```java
public class LoanTest {
    @Test
    public void createLoanExceedingLimitThrowsException() {
        LoanTerms invalidTerms = new LoanTerms(
            Money.of(1_000_000), // exceeds group limit
            ...
        );
        assertThatThrownBy(() -> Loan.createWithTerms(..., invalidTerms, ...))
            .isInstanceOf(LoanLimitExceededException.class);
    }
}
```

### Integration Tests (Persistence)

- [ ] **Create Repository Integration Tests** (in `src/test/java/.../infrastructure/`)
  - [ ] Test repository implementation with R2DBC + Testcontainers
  - [ ] Filename: `*RepositoryIntegrationTest.java`
  - [ ] Use `@DataR2dbcTest` annotation
  - [ ] Verify persistence and event publishing

```java
@DataR2dbcTest
@Import(LoanRepositoryImpl.class)
public class LoanRepositoryIntegrationTest {
    @Test
    public void saveLoanPublishesEvent() {
        Loan loan = Loan.createWithTerms(...);
        loanRepository.save(loan);
        
        verify(eventPublisher).publish(
            argThat(event -> event instanceof LoanCreated)
        );
    }
}
```

### Use Case Tests (Orchestration)

- [ ] **Create Use Case Tests** (in `src/test/java/.../application/`)
  - [ ] Test use case orchestration
  - [ ] Test guardrail enforcement
  - [ ] Mock repositories, external services
  - [ ] Filename: `*UseCaseTest.java`

```java
@SpringBootTest
public class AccrueInterestUseCaseTest {
    @Test
    public void accrueInterestChecksVarianceGuardrail() {
        when(reconciliationService.getVariance()).thenReturn(
            Money.of(-310_000)
        );
        
        assertThatThrownBy(() -> useCase.execute(request))
            .isInstanceOf(VarianceUnresolvedException.class);
    }
}
```

### Running Tests

```bash
# Domain unit tests only (no Spring)
mvn -pl :loan-service test -Dtest=*Test

# Integration tests only
mvn -pl :loan-service test -Dtest=*IntegrationTest

# All tests
mvn -pl :loan-service test

# With coverage
mvn -pl :loan-service clean test jacoco:report
```

---

## Phase: Documentation

- [ ] **Update Service README**
  - [ ] Aggregate diagram (ASCII or Mermaid)
  - [ ] Value objects list
  - [ ] Domain events emitted
  - [ ] Key invariants

- [ ] **Create ADR** (if major decision)
  - [ ] Why this aggregate design?
  - [ ] How does it enforce invariants?
  - [ ] Tradeoffs considered

- [ ] **OpenAPI Contract**
  - [ ] `/swagger-ui.html` works
  - [ ] Schemas for request/response DTOs
  - [ ] Error responses documented

---

## Phase: Code Review Checklist

Before marking task done, verify:

### Domain Model
- [ ] All mutable state private (no direct field access)
- [ ] All factory methods validate invariants
- [ ] Value objects are immutable
- [ ] Domain events emitted after state changes
- [ ] Repository interfaces define business queries (not row-level)

### Testing
- [ ] Domain unit tests exist (no Spring)
- [ ] Integration tests verify persistence
- [ ] Use case tests verify guardrails
- [ ] Test coverage ≥ 80% for domain logic

### Code Quality
- [ ] No business logic in controllers
- [ ] No smart constructors (use factories)
- [ ] No anemic models
- [ ] Naming reflects domain language (LoanStatus, not LoanStat)

### Documentation
- [ ] Service README documents aggregates
- [ ] OpenAPI contracts complete
- [ ] Javadoc on public domain methods (the "why", not "what")

---

## Quick Reference: Domain Model Layers

| Layer | Responsibility | Files |
|-------|-----------------|-------|
| **api/** | HTTP endpoints, request/response DTOs | `*Controller.java`, `*Request.java`, `*Response.java` |
| **application/** | Use cases, orchestration, guardrails | `*UseCase.java`, `*Service.java` |
| **domain/aggregate/** | Mutable entities, aggregate roots | `Loan.java`, `Transaction.java` |
| **domain/value/** | Immutable value objects | `Money.java`, `LoanTerms.java` |
| **domain/event/** | Domain events | `LoanCreated.java`, `InterestAccrued.java` |
| **domain/service/** | Stateless domain logic | `LoanAgeingService.java` |
| **domain/repository/** | Repository interfaces | `LoanRepository.java` (interface only) |
| **infrastructure/persistence/** | R2DBC adapters, event publishers | `LoanRepositoryImpl.java`, `LoanEntity.java` |
| **infrastructure/messaging/** | Event consumers, message brokers | `EventPublisher.java` |

---

## Anti-Pattern Checklist

❌ Do NOT:
- [ ] Put business logic in controllers
- [ ] Use getter/setter-based "dumb" entities
- [ ] Mutate value objects
- [ ] Constructor as factory (use static factory methods instead)
- [ ] Expose repositories to controllers (use use cases)
- [ ] Mix domain logic with Spring annotations
- [ ] Query by row (use aggregate queries instead)
- [ ] Expose domain objects in API responses (use DTOs)

✅ Do:
- [ ] Encapsulate business logic in aggregates
- [ ] Use factory methods for complex creation
- [ ] Make value objects immutable
- [ ] Define repository as interface (implement in infrastructure)
- [ ] Emit domain events after state changes
- [ ] Test domain logic without Spring
- [ ] Use use cases to orchestrate
- [ ] Map domain objects to DTOs at API boundary

