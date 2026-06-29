# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**KobaTrust** is a group fund management platform replacing manual Excel ledgers for a 12-member peer savings-and-lending group (WANA Trust Fund). The system is a **system-of-record and analytics layer only**—it does not move money (M-Koba/M-Pesa handles payments).

**Key constraints:**
- Book-vs-bank reconciliation must reach zero variance (existing data shows −310,000 variance + 1,570,000 interest discrepancy)
- 15 of 26 loans are past their end date → loan ageing is first-class
- Negative pool balance must be prevented by guardrail enforcement
- All member contributions, loans, repayments, interest (5%/month), and penalties must be fully attributed per member
- API-first design: web (React) Release 1, then React Native Release 2 reusing the same BFF

**Authoritative source:** `KobaTrust_ClaudeCode_MetaPrompt.md` (this file's parent spec). Treat it as the requirements bible.

---

## Operating Discipline

Apply these three skills at every task:

1. **Superpowers** — workflow discipline: brainstorm → plan/spec → approval → test-first implementation → verify → commit in small steps. Never batch unrelated changes; never skip the plan.
2. **Karpathy** — comprehension before code; first principles; smallest working change; no premature abstraction; tight build-run-verify loops; explain *why* in commits and ADRs.
3. **Anthropic Frontend Design** — all UI work (web + mobile). Define a coherent design language (tokens, typography, spacing, colour, motion) optimised for dense financial tables on desktop first.

---

## Rich Domain Model Architecture

**KobaTrust uses a rich domain model approach** to encapsulate business logic at the domain layer, decoupling from infrastructure and application layers. This ensures:

- **Business logic lives in the domain** (not anemic entities, not scattered in application logic)
- **Value objects** represent immutable financial concepts (Money, LoanTerms, InterestCalculation)
- **Aggregates** enforce invariants (e.g., a Loan cannot exceed group limits; Interest is always 5%/month or configurable per group)
- **Domain events** capture state transitions (LoanCreated, InterestAccrued, VarianceResolved)
- **Repositories** abstract persistence, queries operate on rich objects, not rows
- **Application layer orchestrates**, domain layer rules

**Layering per service:**
```
api/                → REST adapters, OpenAPI contracts, request/response DTOs
application/        → Use cases, orchestration, transaction management
domain/
  ├── entities/     → Loan, Transaction, Member (mutable aggregates with ID)
  ├── value-objects/ → Money, LoanTerms, Interest, PenaltyPolicy (immutable)
  ├── events/       → DomainEvent, LoanCreated, InterestAccrued
  ├── repositories/ → LoanRepository, TransactionRepository (interfaces, not impl)
  └── services/     → LoanAgeingService, InterestCalculationService (domain logic)
infrastructure/
  ├── persistence/  → Spring Data R2DBC adapters, database migrations
  ├── messaging/    → Event publisher, Kafka/RabbitMQ connectors
  └── external/     → Third-party integrations (Keycloak, etc.)
```

**Key principles:**
- **Aggregate boundaries:** Loan is an aggregate root; LoanRepayment is an entity within Loan, not standalone
- **Invariant enforcement:** Loan calculates interest, penalties internally; guardrails (reconciliation) are enforced as events + external checks
- **No smart constructors:** Use factory methods or builders for complex object creation (e.g., `Loan.createWithTerms(...)`)
- **Domain language:** Code uses business terms (LoanStatus, InterestCycle, VarianceResolution) not database terms
- **Testing:** Unit test domain logic without Spring; test persistence in integration tests

---

## Architecture & Technology Stack

### High-Level Architecture

**Edge + BFF:**
- `gateway-service` (Spring Cloud Gateway) — single entry point, OAuth2 relay, route aggregation, resilience (circuit breaker / retry / timeout), client-tailored profiles (web-bff, mobile-bff)

**Platform infrastructure:**
- `config-service` (Spring Cloud Config Server) — externalised 12-factor configuration
- `discovery-service` (Eureka) — service registration and discovery

**Reactive microservices (Spring Boot WebFlux + R2DBC, non-blocking end-to-end):**
- `identity-group-service` — members, groups, roles (TREASURER / MEMBER / ADMIN), group rules (contribution amount, rate, penalty policy, loan limits)
- `ledger-service` — transaction journal; computes running balance (single source of truth)
- `loan-service` — loan register, interest accrual, terms, status (Active / Overdue / Settled), ageing
- `reconciliation-service` — captures externally-read M-Koba balance, computes book-vs-bank variance, blocks unresolved variance, enforces no-negative-pool rule
- `analytics-service` — funds requested-vs-disbursed, arrears, per-member attribution, share-out projection
- `notification-service` — due/overdue alerts (mobile push integration)

**Data:** PostgreSQL (one schema per service), R2DBC for runtime access, Flyway for schema migrations (JDBC step)

**Security:** Keycloak (OIDC provider), one realm with clients for web, mobile, and gateway; JWT validation per service; role-based method/route protection; least privilege everywhere

**Observability:**
- **Logs:** structured JSON with traceId/spanId → Logstash → Elasticsearch → Kibana
- **Metrics & traces:** Micrometer → Prometheus (or Elastic APM); `/actuator/prometheus` per service
- Spring Boot Actuator (health, metrics) on every service

**Containerisation:** Docker Compose for local dev (with override for secrets); Dockerfile + healthcheck per component; optional Kubernetes later

### Per-Service Structure

Each microservice follows **clean/hexagonal layering with rich domain model:**

**Artifact Structure (per service):**
```
src/main/java/tz/co/kobatrust/<service>/
├── api/
│   ├── controller/            → @RestController, @RequestMapping, endpoint definitions
│   ├── dto/request/           → CreateLoanRequest, PostTransactionRequest, etc.
│   ├── dto/response/          → LoanResponse, BalanceResponse (DTOs, NOT domain objects)
│   └── advice/                → @ExceptionHandler, error mapping to HTTP status
│
├── application/
│   ├── usecase/               → *UseCase classes (public interface, single Invoke/Execute method)
│   ├── port/                  → Interface definitions (persistence, messaging, external APIs)
│   └── service/               → Orchestration, cross-aggregate logic, transaction management
│
├── domain/
│   ├── aggregate/             → Loan, Transaction, Member (root entities, ID, mutable state)
│   ├── value/                 → Money, LoanTerms, InterestCalculation, PenaltyPolicy (immutable)
│   ├── event/                 → DomainEvent, LoanCreated, LoanStatusChanged, InterestAccrued
│   ├── repository/            → Repository<T>, LoanRepository, TransactionRepository (interfaces only)
│   └── service/               → LoanAgeingService, InterestCalculationService (stateless domain logic)
│
└── infrastructure/
    ├── persistence/           → LoanRepositoryImpl, TransactionRepositoryImpl (R2DBC adapters)
    ├── messaging/             → EventPublisher, MessageBrokerAdapter (Kafka/RabbitMQ)
    ├── config/                → Spring @Configuration, beans
    └── external/              → Keycloak adapter, third-party integrations
```

**Domain-Driven Design Patterns:**
- **Aggregates:** Loan (root), Transaction (root). Repayment is a value object within Loan.
- **Value Objects:** Money (currency, amount as BigDecimal), LoanTerms (principal, rate, cycle), InterestCalculation (result of domain logic)
- **Repositories:** Query by aggregate ID or predefined criteria (by member, by status); never expose row-based queries
- **Domain Services:** Logic that doesn't fit in a single entity (LoanAgeingService.markOverdue(), InterestCalculationService.calculateCycleInterest())
- **Domain Events:** Emitted after state change (LoanCreated, InterestAccrued), consumed by application layer or messaging bridge
- **Factory Methods:** Loan.createWithInitialTerms(member, principal, rate, group) — encapsulates initialization logic, invariants

**Guardrail Integration:**
- Reconciliation invariants enforced at aggregate level (Loan rejects negative disbursement if pool would go negative without override)
- Domain events (VarianceResolved, LoanStatusChanged) drive state transitions; application layer calls reconciliation-service to validate

Reactive OpenFeign or WebClient for inter-service calls; correlation IDs propagated across all calls.

### Frontend (React Web, Release 1)

- **Redux Toolkit** for app state
- **Context API** for theme, auth, locale (EN + Kiswahili)
- **Axios** with interceptors (bearer token, 401 refresh, correlation ID, error normalisation)
- **React Router v6** with protected routes by role, lazy loading, code-splitting
- **Optimised rendering:** React.memo, useMemo/useCallback, list virtualisation (for large ledger)
- **Custom hooks** for data access and domain logic (useLedger, useLoanAgeing, useReconciliation)
- **TZS formatting** throughout; full i18n EN/SW

### Mobile (React Native, Release 2)

Consumes the same BFF/API; reuse shared types and domain logic; offline capture-and-sync; push notifications (due/overdue).

---

## Repository Structure (Monorepo)

```
kobatrust/
├── docs/                          # C4 models, ADRs, OpenAPI, ERD, runbooks, Kibana dashboards
├── platform/
│   ├── config-service/
│   ├── discovery-service/
│   └── gateway-service/           # BFF (web-bff, mobile-bff routing profiles)
├── services/
│   ├── identity-group-service/
│   ├── ledger-service/
│   ├── loan-service/
│   ├── reconciliation-service/
│   ├── analytics-service/
│   └── notification-service/
├── web/                           # React SPA (Release 1)
├── mobile/                        # React Native (Release 2)
├── deploy/
│   ├── docker-compose.yml
│   ├── docker-compose.override.yml
│   ├── keycloak/                  # realm export, client config
│   └── elk/                       # Logstash pipeline, Kibana dashboards
├── tools/
│   └── workbook-importer/         # one-time migration from WTF .xlsx
└── KobaTrust_ClaudeCode_MetaPrompt.md
```

---

## Common Development Commands

> **Note:** These commands assume the project has been scaffolded using piomin's Spring microservices template. Adjust paths/versions as needed.

### Build & Compile

```bash
# Build all services (Maven)
mvn clean package

# Build a specific service
mvn -pl :identity-group-service clean package

# Build without running tests
mvn clean package -DskipTests
```

### Run Locally (Docker Compose)

```bash
# Bring up the full stack (dev override)
docker-compose -f deploy/docker-compose.yml -f deploy/docker-compose.override.yml up -d

# View logs
docker-compose -f deploy/docker-compose.yml logs -f [service-name]

# Bring down
docker-compose -f deploy/docker-compose.yml down
```

### Tests

```bash
# Run all unit + slice tests
mvn test

# Run tests for a specific service
mvn -pl :ledger-service test

# Run a single test class
mvn -pl :ledger-service test -Dtest=LedgerRepositoryTest

# Run ONLY domain unit tests (no Spring, no database)
mvn -pl :ledger-service test -Dtest=*Test

# Run ONLY repository integration tests
mvn -pl :ledger-service test -Dtest=*RepositoryIntegrationTest

# Run integration/contract tests
mvn verify

# Run tests with coverage
mvn clean test jacoco:report

# Run tests + watch for changes (Maven extensions)
mvn -pl :ledger-service test -Dtest=LoanTest -f pom.xml -X
```

**Testing Strategy by Layer:**
- **Domain unit tests:** No Spring, no database. Test invariants, value objects, aggregates. Fast & focused.
- **Repository integration tests:** Use @DataR2dbcTest with Testcontainers. Verify persistence & event publishing.
- **Use case / application tests:** Test orchestration, guardrail enforcement, cross-service calls.

### Lint & Format

```bash
# Run Checkstyle
mvn checkstyle:check

# Format code with Spotless
mvn spotless:apply

# Check format only
mvn spotless:check
```

### Observability & Health

```bash
# Check service health (Spring Boot Actuator)
curl http://localhost:[port]/actuator/health

# View metrics
curl http://localhost:[port]/actuator/prometheus

# Kibana (ELK) — logs
http://localhost:5601

# Prometheus — metrics
http://localhost:9090
```

### API Documentation

```bash
# OpenAPI/Swagger docs per service
http://localhost:[service-port]/swagger-ui.html

# OpenAPI JSON
http://localhost:[service-port]/v3/api-docs
```

### Database

```bash
# Run Flyway migrations
mvn -pl :ledger-service flyway:migrate

# Validate migrations
mvn flyway:validate
```

---

## Definition of Done (Per Increment)

A change is **not done** unless:

1. **Spec and plan** — preceded by a Superpowers plan/spec and human approval
2. **Domain model** — business logic lives in domain layer (entities, value objects, domain services); no anemic models; aggregates enforce invariants; repository interfaces define persistence contracts
3. **Test-first** — unit tests for domain logic (no Spring, no database); integration tests for repositories; slice tests for use cases; component/RTL tests for React. All reconciliation-critical logic proves **zero variance** on known inputs and rejects negative-pool disbursements
4. **Configuration** — all config externalised via Config Server; no secrets in code or images (use env/secret refs)
5. **Service standards** — Dockerfile + healthcheck, Actuator, Micrometer tracing, structured JSON logs with correlation IDs, OpenAPI, protected endpoints
6. **Quality gates** — lint/format pass, Conventional Commits, small reviewable commit, CI green
7. **Documentation** — `/docs` updated in the same change (ADRs, OpenAPI contracts, diagrams); domain model documented in service README

---

## Domain Model Implementation Guide

### Example: Loan Aggregate

**Domain Entities & Value Objects:**
```java
// Value Object: Money (immutable, currency-aware)
public final class Money {
    private final BigDecimal amount;
    private final Currency currency; // TZS
    
    public Money add(Money other) { /* returns new Money */ }
    public Money multiply(BigDecimal rate) { /* for interest */ }
    public boolean isNegative() { /* for guardrail */ }
}

// Value Object: LoanTerms
public final class LoanTerms {
    private final Money principal;
    private final BigDecimal interestRatePercent; // 5.0
    private final int cycleDays; // 30
    private final LocalDate disbursementDate;
    private final LocalDate endDate;
    
    public int daysOverdue(LocalDate asOf) { /* computed */ }
    public boolean isOverdue(LocalDate asOf) { /* helper */ }
}

// Aggregate Root: Loan
public class Loan {
    private UUID id;
    private UUID borrowerId;
    private LoanTerms terms;
    private LoanStatus status; // ACTIVE, OVERDUE, SETTLED
    private Money totalInterestDue;
    private Money totalPenaltiesDue;
    private List<DomainEvent> domainEvents = new ArrayList<>();
    
    // Factory method: enforces invariants on creation
    public static Loan createWithTerms(UUID borrowerId, LoanTerms terms, GroupRules rules) {
        if (terms.getPrincipal().isGreaterThan(rules.getLoanLimit())) {
            throw new LoanLimitExceededException(borrowerId, terms.getPrincipal());
        }
        Loan loan = new Loan(borrowerId, terms);
        loan.recordEvent(new LoanCreated(loan.id, borrowerId, terms.getPrincipal()));
        return loan;
    }
    
    // Domain method: encapsulates interest accrual logic
    public void accrueInterestForCycle(InterestCycle cycle) {
        if (!status.canAccrueInterest()) {
            throw new InvalidLoanStateException("Cannot accrue on settled loan");
        }
        Money cycleInterest = terms.getPrincipal()
            .multiply(BigDecimal.valueOf(terms.getInterestRatePercent()).divide(BigDecimal.valueOf(100)));
        totalInterestDue = totalInterestDue.add(cycleInterest);
        recordEvent(new InterestAccrued(id, borrowerId, cycleInterest, cycle));
    }
    
    // Domain method: mark overdue, trigger event
    public void markOverdue(LocalDate asOf) {
        if (status != LoanStatus.ACTIVE) {
            throw new InvalidLoanStateException("Only ACTIVE loans can become OVERDUE");
        }
        this.status = LoanStatus.OVERDUE;
        recordEvent(new LoanStatusChanged(id, borrowerId, LoanStatus.ACTIVE, LoanStatus.OVERDUE, asOf));
    }
    
    public List<DomainEvent> getDomainEvents() { return new ArrayList<>(domainEvents); }
    private void recordEvent(DomainEvent event) { domainEvents.add(event); }
}
```

**Repository Pattern:**
```java
// Domain interface (in domain/repository/)
public interface LoanRepository {
    void save(Loan loan); // saves aggregate, publishes events
    Optional<Loan> findById(UUID id);
    List<Loan> findByBorrowerId(UUID borrowerId);
    List<Loan> findByStatus(LoanStatus status);
}

// Infrastructure implementation (in infrastructure/persistence/)
@Repository
public class LoanRepositoryImpl implements LoanRepository {
    private final LoanJpaRepository jpaRepo;
    private final EventPublisher eventPublisher;
    
    @Override
    public void save(Loan loan) {
        // Save aggregate to database
        jpaRepo.save(new LoanEntity(loan));
        // Publish domain events
        loan.getDomainEvents().forEach(eventPublisher::publish);
    }
    
    @Override
    public Optional<Loan> findById(UUID id) {
        return jpaRepo.findById(id).map(LoanEntity::toDomain);
    }
}
```

### Testing Strategy

**Unit Tests (domain logic, no Spring, no database):**
```java
// Pure domain logic test
public class LoanTest {
    
    @Test
    public void accrueInterestIncreasesDue() {
        Loan loan = Loan.createWithTerms(
            BORROWER_ID,
            new LoanTerms(Money.of(1000), BigDecimal.valueOf(5.0), 30, ...),
            groupRules
        );
        
        loan.accrueInterestForCycle(cycle1);
        
        assertThat(loan.getTotalInterestDue())
            .isEqualTo(Money.of(50)); // 1000 * 5%
    }
    
    @Test
    public void loanExceedingLimitThrowsException() {
        LoanTerms invalidTerms = new LoanTerms(
            Money.of(1_000_000), // exceeds group limit of 500K
            ...
        );
        
        assertThatThrownBy(() -> Loan.createWithTerms(BORROWER_ID, invalidTerms, groupRules))
            .isInstanceOf(LoanLimitExceededException.class);
    }
}
```

**Integration Tests (persistence & events):**
```java
// Test repository + event publishing
@DataR2dbcTest
@Import(LoanRepositoryImpl.class)
public class LoanRepositoryIntegrationTest {
    
    @Test
    public void saveLoanPublishesEvent(EventPublisher eventPublisher) {
        Loan loan = Loan.createWithTerms(...);
        
        loanRepository.save(loan);
        
        verify(eventPublisher).publish(
            argThat(event -> event instanceof LoanCreated)
        );
    }
}
```

**Use Case / Application Layer Tests:**
```java
// Test orchestration & guardrails
@SpringBootTest
public class AccrueInterestUseCaseTest {
    
    @Test
    public void accrueInterestChecksReconciliation() {
        // Variance is unresolved
        when(reconciliationService.getVariance()).thenReturn(new Money(BigDecimal.valueOf(-310_000)));
        
        LoanAccrueInterestRequest request = new LoanAccrueInterestRequest(loanId, cycle);
        
        assertThatThrownBy(() -> accrueInterestUseCase.execute(request))
            .isInstanceOf(VarianceUnresolvedException.class);
    }
}
```

---

## Key Principles & Guardrails

**Business Logic:**
- **Reconciliation is sacred.** Every transaction must reconcile to zero variance. Book-vs-bank mismatches block unresolved changes.
- **No negative pool.** Any disbursement that would take the pool negative is rejected (with logged, approved override available).
- **Full attribution.** Every transaction (contribution, loan, repayment, interest, penalty) must be traceable to a member.
- **Loan ageing is first-class.** Overdue loans are tracked, highlighted, and included in analytics from day one.

**Architecture & Code Quality:**
- **Rich domain model.** Business logic lives in the domain layer (entities, value objects, domain services). No anemic models; no business logic in controllers or repositories. Aggregates enforce invariants; value objects are immutable.
- **Test domain logic without Spring.** Unit tests focus on domain logic (no @SpringBootTest, no database). Integration tests verify repositories. Use case tests verify orchestration and guardrails.
- **No smart entity constructors.** Use factory methods or builders; constructors are private. Example: `Loan.createWithTerms()` enforces invariants.
- **Value objects are immutable.** Money, LoanTerms, InterestCalculation never change; operations return new instances.
- **Repositories are interfaces in domain, implementations in infrastructure.** Query by aggregate ID or predefined criteria; never expose row-level queries.

**Deployment & Observability:**
- **API-first.** The BFF and microservices are designed to be consumed by both React web (Release 1) and React Native (Release 2) without rebuild.
- **Observable by default.** Structured logs, correlation IDs, metrics, and traces are built in, not bolted on.
- **Small increments.** Phase by phase. Stop for human review at each gate.

---

## Domain Model Anti-Patterns to Avoid

**❌ Anemic Models (Business logic in application layer)**
```java
// BAD: Entity is just a data holder
public class Loan {
    public UUID id;
    public UUID borrowerId;
    public BigDecimal principal;
    public BigDecimal interestRate;
    // ... getters/setters only
}

// BAD: Logic lives in application service
@Service
public class LoanService {
    public void accrueInterest(UUID loanId) {
        Loan loan = repo.findById(loanId);
        BigDecimal interest = loan.getPrincipal()
            .multiply(loan.getInterestRate())
            .divide(BigDecimal.valueOf(100));
        loan.setTotalInterestDue(loan.getTotalInterestDue().add(interest));
        repo.save(loan);
    }
}
```

**✅ CORRECT: Rich domain logic in aggregate**
```java
// GOOD: Entity enforces invariants
public class Loan {
    private UUID id;
    private UUID borrowerId;
    private LoanTerms terms; // Value object
    
    public void accrueInterestForCycle(InterestCycle cycle) {
        // Encapsulated logic; validates state
        Money interest = terms.calculateInterest();
        this.totalInterestDue = totalInterestDue.add(interest);
        recordEvent(new InterestAccrued(id, borrowerId, interest, cycle));
    }
}
```

**❌ Mutable Value Objects**
```java
// BAD: Money is mutable
public class Money {
    private BigDecimal amount;
    public void add(Money other) {
        this.amount = this.amount.add(other.amount); // mutation!
    }
}
```

**✅ CORRECT: Value objects are immutable**
```java
// GOOD: Money is immutable
public final class Money {
    private final BigDecimal amount;
    public Money add(Money other) {
        return new Money(this.amount.add(other.amount)); // returns new instance
    }
}
```

**❌ Smart Entity Constructors**
```java
// BAD: Constructor does too much
public Loan(UUID borrowerId, LoanTerms terms, GroupRules rules) {
    if (terms.getPrincipal().greaterThan(rules.getLoanLimit())) {
        throw new Exception("Limit exceeded");
    }
    // ... complex initialization
}
```

**✅ CORRECT: Factory methods**
```java
// GOOD: Factory is explicit about preconditions
public static Loan createWithTerms(UUID borrowerId, LoanTerms terms, GroupRules rules) {
    validateLoanLimit(borrowerId, terms, rules);
    Loan loan = new Loan(borrowerId, terms); // private constructor
    loan.recordEvent(new LoanCreated(...));
    return loan;
}

private Loan(UUID borrowerId, LoanTerms terms) { // private
    this.borrowerId = borrowerId;
    this.terms = terms;
}
```

**❌ Repository queries expose rows**
```java
// BAD: Row-based query, returns raw data
List<LoanEntity> loans = jpaRepo.findAll(Example.of(criteria));
loans.forEach(e -> { /* manual mapping */ });
```

**✅ CORRECT: Repository queries return aggregates**
```java
// GOOD: Query by business criteria, returns rich objects
List<Loan> overdueLoans = loanRepository.findByStatus(LoanStatus.OVERDUE);
```

**❌ Business logic in controller**
```java
// BAD: Controller has business logic
@PostMapping("/loans/{id}/accrue-interest")
public void accrueInterest(@PathVariable UUID id) {
    Loan loan = loanRepository.findById(id);
    // ... calculation logic mixed with HTTP handling
}
```

**✅ CORRECT: Controller delegates to use case**
```java
// GOOD: Use case encapsulates orchestration
@PostMapping("/loans/{id}/accrue-interest")
public void accrueInterest(@PathVariable UUID id) {
    AccrueInterestRequest request = new AccrueInterestRequest(id);
    accrueInterestUseCase.execute(request); // orchestration + guardrails
}
```

---

## Execution Phases

1. **Phase 0 — Validation:** Workbook importer; reproduce existing summaries; surface discrepancies; confirm data model. **GO/NO-GO gate.**
2. **Phase 1 — Architecture & design:** Scaffold per piomin; lock OpenAPI contract; C4/ADRs; design system; Keycloak realm.
3. **Phase 2 — Core MVP:** Identity/group, ledger, loan register, reconciliation; React shell with auth, protected routes.
4. **Phase 3 — Analytics:** Requested-vs-disbursed, arrears, attribution, share-out, dashboards, exports.
5. **Phase 4 — Web pilot:** App + Excel side-by-side; reconcile to zero; harden.
6. **Phase 5 — Release 1 go-live:** Security review, ELK hardening. **Decision gate for mobile.**
7. **Phase 6 — Mobile:** React Native on same BFF; offline capture-and-sync; push notifications.
8. **Phase 7 — Release 2 go-live:** Mobile field hardening and distribution.

---

## Important References

- **Specification:** `KobaTrust_ClaudeCode_MetaPrompt.md` (authoritative requirements, phases, guardrails)
- **Architecture template:** `piomin/sample-spring-microservices-new` (Spring Cloud microservices pattern)
- **Skills to use:** Superpowers (discipline), Karpathy (engineering rigor), Anthropic Frontend Design (UI/UX)
- **Domain rules:** 5%/month interest, configurable penalties, no negative pool, full attribution, overdue tracking

---

## Before Scaffolding (Confirmations Needed)

Before generating the project, confirm:

1. Final **product name** and Java package base (placeholder: `tz.co.kobatrust`)
2. Exact **piomin template tag/commit** and target **Java / Spring Boot / Spring Cloud** versions
3. **PostgreSQL + R2DBC** confirmed; Flyway-over-JDBC approach accepted
4. **Keycloak** realm/clients/roles design (`TREASURER`, `MEMBER`, `ADMIN`) and role matrix
5. Domain rules: **interest on partial months / early settlement**, **penalty trigger & amount**, **cycle length & share-out formula**, **authorised approvers**
6. **Scope boundary:** analytics/system-of-record only — **no money movement**

See `KobaTrust_ClaudeCode_MetaPrompt.md` Section 9 for full details.
