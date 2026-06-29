# ADR-002: Microservice Boundaries

**Date:** 2026-06-29  
**Status:** Accepted  
**Context:** KobaTrust is a hybrid Tier 1 (synchronous) + Tier 2 (async) system. Tier 1 services enforce reconciliation guardrails; Tier 2 services compute analytics.

**Decision:**

## Tier 1: Core Synchronous Services (ACID, Strong Consistency)

Each aggregate root owns a schema + service boundary:

1. **identity-group-service** — Members, groups, roles, group rules
   - Aggregate: Member, Group, GroupRole
   - Responsibility: Member management, RBAC, group rules enforcement
   - Dependencies: None (no inter-service calls)
   - Schema: `identity` (3 tables: members, groups, group_roles)

2. **ledger-service** — Transaction journal (system of record)
   - Aggregate: Transaction, RunningBalance
   - Responsibility: Post transactions, compute running balance, emit events
   - Dependencies: Calls reconciliation-service to check variance + negative pool
   - Schema: `ledger` (2 tables: transactions, running_balance)

3. **loan-service** — Loan register, interest, penalties
   - Aggregate: Loan
   - Responsibility: Loan lifecycle, interest accrual, penalties
   - Dependencies: Calls reconciliation-service for negative pool checks
   - Schema: `loan` (2 tables: loans, loan_interest_accruals)

4. **reconciliation-service** — Variance enforcement (THE GUARDRAIL)
   - Aggregate: ReconciliationCycle, ApprovedOverride
   - Responsibility: Enforce variance = 0, reject negative disbursements (guarddrails)
   - Dependencies: Called by ledger-service, loan-service
   - Schema: `reconciliation` (2 tables: reconciliation_cycles, approved_overrides)

## Tier 2: Async Read Services (Eventually Consistent, Denormalized)

1. **analytics-service** — Dashboard, reports, attribution
   - Consumed events: TransactionPosted, LoanStatusChanged, InterestAccrued
   - Responsibility: Per-member summary, arrears, ageing, pipeline
   - Dependencies: Reads from denormalized tables updated by event handlers

2. **notification-service** — Alerts, push, email
   - Consumed events: LoanStatusChanged (overdue), VarianceResolved
   - Responsibility: Send due/overdue alerts, reconciliation notifications

## Platform Services

1. **gateway-service** — API Gateway (BFF), OAuth2 relay, routing
2. **config-service** — Spring Cloud Config Server (12-factor)
3. **discovery-service** — Eureka (service registration/discovery)

---

## Rationale

**Why separate services?**
- Reconciliation (variance, negative pool) is a cross-cutting guardrail; centralizing in reconciliation-service reduces coupling
- Ledger (transaction journal) is append-only; isolating makes audit trail clear
- Loans have complex state machine (ACTIVE → OVERDUE → SETTLED); separate service allows focused domain logic
- Analytics can lag; async Tier 2 avoids impacting Tier 1 writes

**Why not separate per-member?**
- Would fragment ledger entries; breaks audit trail
- Reconciliation requires group-wide view of variance

**Why async Tier 2?**
- Analytics (dashboards, reports) don't affect writes
- Event-driven allows rebuilding from history
- Eventual consistency acceptable for read views

---

## Trade-offs

| Aspect | Benefit | Cost |
|--------|---------|------|
| Separate reconciliation-service | Single source of truth for guardrails | Extra network hop for every write |
| Async Tier 2 | Decouples analytics from core writes | Eventual consistency (reports lag) |
| One schema per service | Isolation, clear boundaries | Can't easily join across services |

---

## References

- `/docs/domain-models/DOMAIN-MODELS.md` — Aggregate definitions per service
- `/docs/openapi/` — API contracts for each service
