# Reconciliation Service

**Purpose:** System-of-record for book-vs-bank variance tracking and resolution. Enforces zero-variance guardrails and enables Excel-based reconciliation workflows.

**Phase:** Phase 4 (Web Pilot) - Active

---

## Architecture

### Layering

```
api/
  ├── controller/         REST endpoints (@RestController)
  ├── dto/request/        Request DTOs
  ├── dto/response/       Response DTOs
  └── advice/             Exception handlers (@ControllerAdvice)

application/
  ├── usecase/            Business orchestration (single public method)
  ├── dto/                Internal transfer objects
  └── port/               Interface contracts to infrastructure

domain/
  ├── aggregate/          ReconciliationCycle (root entity)
  ├── value/              Money, ReconciliationStatus (immutable values)
  ├── event/              DomainEvent, ReconciliationStateTransitioned
  ├── service/            ReconciliationGuardrailService, ReconciliationStateMachine
  └── repository/         Repository interfaces (not implementations)

infrastructure/
  ├── persistence/        R2DBC adapters, entities, repositories impl
  ├── messaging/          Event publisher, Kafka/RabbitMQ
  └── external/           Third-party integrations
```

### Core Concepts

**ReconciliationCycle** (Aggregate Root)
- Represents one variance sync/resolution cycle per group
- Tracks: bookBalance, externalBalance, variance (computed)
- Status: PENDING → PARSING → MATCHING → VARIANCE_RESOLUTION → AUDIT_LOG → RESOLVED

**State Machine**
- Enforces linear workflow progression
- Prevents invalid state transitions
- Generates progress percentage (0-100%)
- Emits domain events per transition

**Guardrail Service**
- Blocks disbursements if variance is PENDING (unresolved)
- Allows RESOLVED or APPROVED_WITH_OVERRIDE to proceed
- Throws VarianceUnresolvedException on violation

---

## API Endpoints

### REST Contract

```
POST   /api/reconciliation/sync
       Sync external balance from M-Koba, compute variance
       Request:  SyncExternalBalanceRequest (externalBalance)
       Response: SyncExternalBalanceResponse (cycle details)
       Status:   201 CREATED

POST   /api/reconciliation/resolve
       Resolve variance by manual entry correction
       Request:  ResolveVarianceRequest (reconciliationId, notes)
       Response: ResolveVarianceResponse (final variance)
       Status:   200 OK

GET    /api/reconciliation/groups/{groupId}/variance-blocks
       Check if unresolved variance blocks operations
       Response: CheckVarianceBlocksResponse (blocksOperations: boolean)
       Status:   200 OK

POST   /api/reconciliation/override/approve
       Approve disbursement with negative pool or variance waiver
       Request:  ApproveLoanDisbursementWithNegativePoolOverrideRequest
       Response: ApproveOverrideResponse (overrideId)
       Status:   201 CREATED

GET    /api/reconciliation/groups/{groupId}/negative-pool-allowed
       Check if negative pool disbursement is allowed
       Params:   memberId, amount
       Response: CheckNegativePoolAllowsResponse (allowed: boolean)
       Status:   200 OK

GET    /api/reconciliation/groups/{groupId}/status
       Retrieve current reconciliation status + active overrides
       Response: GetReconciliationStatusResponse
       Status:   200 OK
```

### Security

- **OAuth2 Resource Server** - JWT validation via Keycloak
- **Role-based routes** - TREASURER/ADMIN required
- **No endpoint is public** - All require valid token

---

## Workflow: Excel Reconciliation

### Happy Path (Normal Resolution)

```
1. PENDING (variance synced from M-Koba)
   reconciliationCycle.transitionTo(PARSING, "Excel received")
   
2. PARSING (250 transactions extracted)
   reconciliationCycle.advanceWorkflow(MATCHING, "Parsed transactions")
   
3. MATCHING (248 matched, 2 unmatched)
   reconciliationCycle.advanceWorkflow(VARIANCE_RESOLUTION, "Matching complete")
   
4. VARIANCE_RESOLUTION (2 pending deposits identified = 5000)
   reconciliationCycle.advanceWorkflow(AUDIT_LOG, "Variance confirmed")
   
5. AUDIT_LOG (trail recorded)
   reconciliationCycle.resolveVariance("Deposits confirmed")
   
6. RESOLVED (variance = 0)
   Progress: 100%
```

### Guardrail: Unresolved Variance Blocks Disbursement

```
treasurerRequest → loanService.disburseBorrow() 
  → guards via reconciliationService.checkVarianceBlocks()
  → if PENDING: throws VarianceUnresolvedException ❌
  → if RESOLVED or APPROVED_WITH_OVERRIDE: allows ✅
```

### Override Path

```
PENDING (variance = 5000, treasurer approval awaited)
  ↓
approveWithOverride("Timing difference; deposits expected by week-end")
  ↓
APPROVED_WITH_OVERRIDE (allows disbursements despite variance)
```

---

## Testing

### Unit Tests (No Spring, No DB)

```
Domain Logic:
- ReconciliationCycleTest - Aggregate behavior
- ReconciliationStateMachineTest - State transitions (11 tests)
- ReconciliationGuardrailServiceTest - Blocking rules
- MoneyTest - Value object arithmetic
- ApprovedOverrideTest - Override tracking
```

### Integration Tests (With Spring, Real DB via Testcontainers)

```
Workflow Tests:
- ReconciliationWorkflowIntegrationTest - Complete workflows (12 tests)
- ReconciliationCycleStateTransitionTest - State machine integration (9 tests)

E2E Scenarios:
- ReconciliationE2eScenarioTest - Real-world workflows (8 tests)

Repository Tests:
- ReconciliationCycleRepositoryIntegrationTest - Persistence layer
- ApprovedOverrideRepositoryIntegrationTest - Override storage
```

### Run Tests

```bash
# All tests
mvn -pl :reconciliation-service test

# Unit tests only
mvn -pl :reconciliation-service test -Dtest=*Test

# Integration tests only
mvn -pl :reconciliation-service test -Dtest=*IntegrationTest

# E2E scenarios
mvn -pl :reconciliation-service test -Dtest=*E2eScenarioTest

# Coverage
mvn -pl :reconciliation-service test jacoco:report
```

---

## Configuration

### Properties

```yaml
spring:
  application:
    name: reconciliation-service
  jpa:
    hibernate:
      ddl-auto: validate  # Flyway manages schema
  datasource:
    url: jdbc:postgresql://postgres:5432/reconciliation
    username: ${DB_USER}
    password: ${DB_PASSWORD}

management:
  endpoints:
    web:
      exposure:
        include: health,metrics,prometheus
```

### Keycloak Roles

```
TREASURER   - Sync variance, approve overrides, resolve manually
ADMIN       - All treasurer permissions + manage groups
MEMBER      - View-only access to own reconciliation cycles
```

---

## Deployment

### Docker

```bash
# Build
docker build -f services/reconciliation-service/Dockerfile -t reconciliation-service:1.0 .

# Run (with Docker Compose)
docker-compose -f deploy/docker-compose.yml up reconciliation-service
```

### Health Check

```
GET http://localhost:8085/actuator/health/liveness
GET http://localhost:8085/actuator/health/readiness
GET http://localhost:8085/actuator/prometheus
```

### Database Migrations

```bash
# Run Flyway migrations
mvn -pl :reconciliation-service flyway:migrate

# Validate
mvn -pl :reconciliation-service flyway:validate
```

---

## Observability

### Logs

Structured JSON with traceId/spanId:
```json
{
  "timestamp": "2026-07-05T21:00:00Z",
  "level": "INFO",
  "logger": "tz.co.kobatrust.reconciliation.application.usecase.SyncExternalBalanceUseCase",
  "message": "Variance synced",
  "traceId": "4ba3f1d1a6c55a71",
  "spanId": "e60e8ac7d51f319f",
  "groupId": "a0b1c2d3-e4f5-...",
  "variance": 5000
}
```

### Metrics

Prometheus-compatible (`:8085/actuator/prometheus`):
```
reconciliation_cycles_created_total
reconciliation_cycles_resolved_total
reconciliation_variance_gauge{groupId="..."}
reconciliation_override_approvals_total
```

### Distributed Tracing

Micrometer + Spring Cloud Sleuth:
- Correlation IDs propagated across services
- Trace logs in Elasticsearch/Kibana

---

## Common Workflows

### Scenario 1: Normal Resolution

```java
// Treasurer syncs external balance
ReconciliationCycle cycle = syncExternalBalanceUseCase
  .execute(new SyncExternalBalanceRequest(groupId, new BigDecimal("100000")))
  .block();
// Status: PENDING, Variance: 5000

// Excel workflow progresses...
cycle.transitionTo(PARSING, "Excel received");
cycle.advanceWorkflow(MATCHING, "Matched 248/250");
cycle.advanceWorkflow(VARIANCE_RESOLUTION, "2 unmatched = 5000");
cycle.advanceWorkflow(AUDIT_LOG, "Audit recorded");

// Resolve variance
cycle.resolveVariance("Deposits confirmed in ledger");
// Status: RESOLVED
```

### Scenario 2: Variance Blocks Disbursement

```java
// Treasurer tries to disburse loan during unresolved variance
checkVarianceBlocksUseCase.execute(groupId)
  .filter(response -> !response.blocksOperations())
  .switchIfEmpty(Mono.error(new VarianceUnresolvedException()))
  .block();
// Throws VarianceUnresolvedException if variance PENDING ❌
```

### Scenario 3: Override Approval

```java
// Treasurer approves variance with waiver
approveOverrideUseCase.execute(new ApproveLoanDisbursementWithNegativePoolOverrideRequest(
  groupId,
  memberId,
  amount,
  "Timing difference; deposits expected by week-end"
)).block();
// Now disbursements allowed despite pending variance ✅
```

---

## Troubleshooting

| Issue | Diagnosis | Solution |
|-------|-----------|----------|
| VarianceUnresolvedException | Variance PENDING, disbursement attempted | Resolve variance or approve override |
| NegativePoolException | Pool would go negative | Check negative-pool-allowed endpoint |
| Stale reconciliation data | Cache not refreshed | Clear Redis cache or restart service |
| Database migration failed | Schema mismatch | Check Flyway scripts in `/db/migration` |

---

## Related Documentation

- **C4 Model:** `/docs/c4-diagrams/c4-model.md`
- **Domain Model:** `/docs/domain-models/DOMAIN-MODELS.md`
- **ADRs:** `/docs/adrs/ADR-001-*.md`
- **API Contract:** OpenAPI at `:8085/swagger-ui.html`

---

## Support & Escalation

- **Issues:** File tickets under "Reconciliation Service" label
- **On-call:** Check PagerDuty schedule
- **Security:** Report to security@kobatrust.local
