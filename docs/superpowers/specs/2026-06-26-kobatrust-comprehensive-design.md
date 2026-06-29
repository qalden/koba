# KobaTrust Platform — Comprehensive Architecture & Implementation Design

**Date:** 2026-06-26  
**Status:** Ready for Review  
**Author:** Claude Code (Brainstorming Agent)  
**Version:** 1.0

---

## Executive Summary

**KobaTrust** is a production-grade group fund management system replacing manual Excel ledgers for a 12-member peer savings-and-lending group (WANA Trust Fund). The system is a **system-of-record and analytics layer only** — it does not move money (M-Koba/M-Pesa handles payments).

### Key Constraints (Non-Negotiable)
- **Book-vs-bank reconciliation must reach zero variance** (existing Excel has −310,000 variance)
- **Negative pool balance must be prevented** by guardrail enforcement (logged override required)
- **All transactions fully attributed per member** (no orphaned penalties)
- **Loan ageing is first-class** (15 of 26 loans are past end date)
- **API-first architecture** (web Release 1, then React Native Release 2 reusing same BFF)

### Deployment Model
**Hybrid/Flexible:** Docker Compose foundation (local dev, test), Kubernetes-ready structure (no hard K8s requirement now, but designed for future migration).

### Timeline
**24 weeks (6 months)** across 7 phases, 1–3 developers:
- Phase 0–2: 8 weeks (validation + architecture + MVP)
- Phase 3–5: 6 weeks (analytics + pilot + Release 1 go-live)
- Phase 6–7: 4 weeks (mobile + Release 2 go-live)

---

## 1. Architecture Overview (Hybrid Tier 1 + Tier 2)

### 1.1 System Topology

```
┌─────────────────────────────────────────────────────────────────────┐
│ CLIENT LAYER                                                        │
├─────────────────────────────────────────────────────────────────────┤
│  Web Browser (React SPA)     │     Mobile App (React Native)        │
└───────────────┬──────────────┴──────────────┬───────────────────────┘
                │ HTTPS + Keycloak OAuth2    │
┌───────────────┴──────────────────────────────┴───────────────────────┐
│ EDGE LAYER: gateway-service (Spring Cloud Gateway / BFF)            │
├─────────────────────────────────────────────────────────────────────┤
│ • OAuth2 TokenRelay (Keycloak → downstream)                         │
│ • web-bff routing profile (full payloads)                           │
│ • mobile-bff routing profile (lightweight payloads)                 │
│ • Rate limiting, CORS, correlation IDs, resilience                 │
└───────────────┬─────────────────────────────────────────────────────┘
                │
┌───────────────┴──────────────────────────────────────────────────────┐
│ TIER 1: CORE SYNCHRONOUS (ACID, Strong Consistency)                 │
├─────────────────────────────────────────────────────────────────────┤
│                                                                     │
│ identity-group-service ◄─ ledger-service ◄─ loan-service          │
│ (members, groups,        (transaction     (register, interest,     │
│  roles, rules)           journal, balance) ageing, penalties)      │
│                                                                     │
│                  reconciliation-service (THE GUARDRAIL)            │
│         (blocks unresolved variance, rejects negative pool)         │
│                                                                     │
│ ↓ PostgreSQL (1 schema per service, R2DBC)                         │
│ ↓ Event stream (Kafka/RabbitMQ) → Tier 2                           │
└───────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────┐
│ TIER 2: ASYNC READ SERVICES (Eventually Consistent, Denormalized)   │
├─────────────────────────────────────────────────────────────────────┤
│                                                                     │
│ analytics-service ◄──── notification-service                       │
│ (per-member summary,     (overdue alerts, push,                    │
│  arrears, ageing,        email, SMS)                               │
│  pipeline, reports)                                                │
│                                                                     │
│ ↓ PostgreSQL (read-only schemas, updated by events)                │
└─────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────┐
│ PLATFORM INFRASTRUCTURE                                             │
├─────────────────────────────────────────────────────────────────────┤
│ • Keycloak (OIDC, realm: kobatrust, clients: web/mobile/gateway)   │
│ • Config Server (Spring Cloud Config, externalized 12-factor)      │
│ • Eureka (service discovery, optional for hybrid)                  │
│ • ELK Stack (Elasticsearch, Logstash, Kibana)                      │
│ • Micrometer (Prometheus metrics + traces)                         │
│ • Docker Compose (local dev, test; Kubernetes-ready)               │
└─────────────────────────────────────────────────────────────────────┘
```

### 1.2 Design Rationale

**Why Hybrid (Tier 1 + Tier 2)?**
- **Tier 1 (core):** ACID + strong consistency = reconciliation guardrails are bulletproof
- **Tier 2 (async):** Read-only denormalized views = scalable analytics without tight coupling
- **Event-driven:** Loose coupling between tiers; Tier 2 can be rebuilt anytime from event history
- **Simplicity for aggressive timeline:** Fewer moving parts than full microservices (7 services), easier debugging
- **Future-proof:** Can evolve to full microservices per service if needed; event architecture already in place

### 1.3 Rich Domain Model

**All Tier 1 services use Domain-Driven Design (DDD) with rich domain models:**
- **Aggregates:** Entities (Loan, Transaction, Member) own consistency boundaries; enforce invariants
- **Value Objects:** Immutable concepts (Money, LoanTerms, InterestRate) with no ID
- **Domain Events:** State transitions captured as events (LoanCreated, InterestAccrued, VarianceResolved)
- **Repository Pattern:** Interfaces in domain layer, implementations in infrastructure; queries return aggregates, not rows
- **Domain Services:** Stateless logic coordinating multiple aggregates (LoanAgeingService, InterestCalculationService)

**Layering (per service):**
- **api/** — REST endpoints, request/response DTOs (NOT domain objects)
- **application/** — Use cases, orchestration, guardrail checks, transaction management
- **domain/** — Aggregates, value objects, domain services, domain events, repository interfaces
- **infrastructure/** — R2DBC persistence adapters, event publishers, external integrations

**Benefits:**
- Encapsulation: Business rules enforced at aggregate boundary (no invalid Loan states possible)
- Testability: Domain logic tested without Spring, database, or HTTP infrastructure
- Clarity: Single place to understand "how does interest accrual work?" (in Loan.accrueInterestForCycle())
- Maintainability: Changes to business rules localized to domain layer
- See: `/docs/adrs/ADR-001-rich-domain-model.md` and `/docs/domain-models/DOMAIN-MODELS.md`

---

## 2. Tier 1: Core Synchronous Services (The Guardrail Layer)

### 2.1 Service Breakdown

#### **identity-group-service**
- **Entities:** Member, Group, GroupRule, Role
- **Responsibility:** Member management, group rules, role-based access control
- **Key APIs:**
  - `POST /members` — create member (name, email, phone)
  - `GET /members` — list all members
  - `PATCH /members/{id}` — update (name, email, phone, status)
  - `PATCH /members/{id}/suspend` — suspend (blocks from borrowing)
  - `POST /groups/{id}/rules` — configure rules (contribution amount, interest rate, penalty policy)
  - `POST /roles` — assign role (TREASURER, MEMBER, ADMIN)
- **Constraints:**
  - Email unique
  - Member status ∈ {ACTIVE, SUSPENDED}
  - Roles: TREASURER (write reconciliation), MEMBER (read own), ADMIN (full access)

#### **ledger-service (System of Record)**
- **Entities:** Transaction, RunningBalance, ReconciliationCheckpoint
- **Responsibility:** Transaction journal; single source of truth for pool balance
- **Key APIs:**
  - `POST /transactions` — post transaction (CONTRIBUTION, LOAN_DISBURSEMENT, REPAYMENT, INTEREST_ACCRUAL, PENALTY_ACCRUAL, RECONCILIATION_ADJ)
  - `GET /balance` — current running balance, breakdown (contributions, loans, repayments, interest, penalties)
  - `GET /balance?as_of=YYYY-MM-DD` — balance at historical date
  - `GET /transactions` — paginated ledger (filterable by member, type, date)
  - `GET /variance` — current book-vs-bank variance
- **Guardrail Integration:**
  - Before any write: call `reconciliation-service.checkVariance()` → if variance ≠ 0, return 409 (block)
  - Before LOAN_DISBURSEMENT/REPAYMENT: call `reconciliation-service.checkNegativePool()` → if would go negative (and no override), return 422
- **Events Emitted:**
  - `TransactionPosted` (type, amount, member_id, posted_at) → consumed by analytics, notification
- **Computed View:**
  - RunningBalance (denormalized for fast queries, updated by trigger on transaction insert)

#### **loan-service**
- **Entities:** Loan, LoanInterestAccrual, LoanRepayment, LoanStatus
- **Responsibility:** Loan register, interest accrual, ageing, penalties
- **Key APIs:**
  - `POST /loans` — create loan (member, principal, rate, disbursement_date, end_date)
  - `GET /loans` — list (filterable by status: ACTIVE, OVERDUE, SETTLED, DEFAULTED)
  - `GET /loans/{id}` — detail (principal, interest due, penalties due, days overdue)
  - `PATCH /loans/{id}/repay` — record repayment (amount, date)
  - `PATCH /loans/{id}/waive-penalty` — waive penalties (TREASURER, audit logged)
- **Background Jobs:**
  - Nightly: compute days_overdue, set status = OVERDUE if end_date < today
  - Per-cycle accrual: on disbursement date + every 30 days, accrue interest
- **Interest Calculation (Cycle-Based, 5%/month):**
  - cycle_start = disbursement_date + (N × 30 days)
  - cycle_end = cycle_start + 30 days
  - interest = principal × 5% per cycle
  - Early settlement: interest prorated (days_remaining / cycle_days × rate)
- **Penalty Model (Waivable with Approval):**
  - Accrues per cycle once loan is overdue: penalty = principal × group.penalty_percent_per_cycle
  - Waivable by TREASURER (reason + audit trail)
- **Events Emitted:**
  - `LoanCreated`
  - `LoanStatusChanged` (status: ACTIVE → OVERDUE) → consumed by notification (triggers alert)
  - `LoanInterestAccrued`, `LoanPenaltyAccrued` → consumed by ledger (posts INTEREST_ACCRUAL, PENALTY_ACCRUAL transactions)

#### **reconciliation-service (THE GUARDRAIL)**
- **Entities:** ReconciliationCycle, VarianceRecord, ApprovedOverride
- **Responsibility:** Enforce reconciliation and negative-pool guardrails; block unresolved variance
- **Key APIs:**
  - `POST /reconciliation/sync` — ingest M-Koba balance (manual entry or API), compute variance (book - m_koba), return status
  - `GET /variance/current` — current variance, status (UNRESOLVED, RESOLVED, OVERRIDDEN)
  - `GET /variance/history` — past cycles (for trend analysis)
  - `POST /overrides` — TREASURER approves negative-pool disbursement (reason, audit logged)
  - `GET /overrides` — override history
- **Critical Methods (Called by other services):**
  - `checkVariance(group_id)` → if variance ≠ 0, return 409 Conflict; else proceed
  - `checkNegativePool(group_id, amount)` → if projected_balance < 0 (and no override), return 422; else proceed
  - `approveOverride(txn_id, reason)` → log override, allow write
- **Guardrail Rules:**
  - **Rule 1:** Unresolved variance blocks all writes (ledger, loan, identity)
  - **Rule 2:** Any disbursement taking pool negative is rejected (422) unless TREASURER override approved
- **Events Emitted:**
  - `ReconciliationEvent` (variance, status, resolved_at) → consumed by analytics, notification

### 2.2 Data Model (PostgreSQL, One Schema Per Service)

```sql
-- identity schema
TABLE members (id UUID PRIMARY KEY, group_id UUID, name VARCHAR, 
               email VARCHAR UNIQUE, phone VARCHAR, 
               status ENUM('ACTIVE', 'SUSPENDED'), created_at TIMESTAMP);
TABLE groups (id UUID PRIMARY KEY, name VARCHAR UNIQUE, 
              contribution_amount DECIMAL, interest_rate_percent DECIMAL DEFAULT 5.0,
              cycle_days INT DEFAULT 30, penalty_percent_per_cycle DECIMAL);
TABLE group_roles (id UUID PRIMARY KEY, group_id UUID, member_id UUID, 
                   role ENUM('TREASURER', 'MEMBER', 'ADMIN'), granted_at TIMESTAMP);

-- ledger schema
TABLE transactions (id UUID PRIMARY KEY, group_id UUID, member_id UUID, 
                   transaction_type ENUM('CONTRIBUTION', 'LOAN_DISBURSEMENT', 
                                         'REPAYMENT', 'INTEREST_ACCRUAL', 
                                         'PENALTY_ACCRUAL', 'RECONCILIATION_ADJ'),
                   amount DECIMAL NOT NULL, reference_loan_id UUID, 
                   status ENUM('PENDING', 'POSTED', 'REVERSED') DEFAULT 'POSTED',
                   posted_at TIMESTAMP, posted_by UUID, notes VARCHAR);
TABLE running_balance (id UUID PRIMARY KEY, group_id UUID, as_of_date DATE,
                       pool_balance DECIMAL, total_contributions DECIMAL,
                       total_loans_disbursed DECIMAL, total_repayments DECIMAL,
                       total_interest_accrued DECIMAL, total_penalties_accrued DECIMAL,
                       computed_at TIMESTAMP, UNIQUE(group_id, as_of_date));

-- loan schema
TABLE loans (id UUID PRIMARY KEY, group_id UUID, borrower_id UUID, 
            principal_amount DECIMAL NOT NULL, interest_rate_percent DECIMAL,
            disbursement_date DATE, end_date DATE, 
            status ENUM('ACTIVE', 'OVERDUE', 'SETTLED', 'DEFAULTED') DEFAULT 'ACTIVE',
            total_interest_due DECIMAL DEFAULT 0, total_interest_paid DECIMAL DEFAULT 0,
            total_penalties_due DECIMAL DEFAULT 0, total_penalties_paid DECIMAL DEFAULT 0,
            total_repaid DECIMAL DEFAULT 0, days_overdue INT DEFAULT 0,
            created_at TIMESTAMP, updated_at TIMESTAMP);
TABLE loan_interest_accruals (id UUID PRIMARY KEY, loan_id UUID, 
                              cycle_start_date DATE, cycle_end_date DATE,
                              interest_amount DECIMAL, 
                              accrual_status ENUM('ACCRUED', 'PAID', 'WAIVED') DEFAULT 'ACCRUED',
                              accrued_at TIMESTAMP, UNIQUE(loan_id, cycle_start_date));

-- reconciliation schema
TABLE reconciliation_cycles (id UUID PRIMARY KEY, group_id UUID, 
                            m_koba_balance DECIMAL, book_balance DECIMAL,
                            variance DECIMAL, 
                            status ENUM('UNRESOLVED', 'RESOLVED', 'OVERRIDDEN') DEFAULT 'UNRESOLVED',
                            resolved_at TIMESTAMP, resolved_by UUID,
                            created_at TIMESTAMP, updated_at TIMESTAMP);
TABLE approved_overrides (id UUID PRIMARY KEY, reconciliation_cycle_id UUID,
                         override_type ENUM('NEGATIVE_POOL_DISBURSEMENT', 'VARIANCE_WAIVER'),
                         approver_id UUID NOT NULL, reason TEXT, 
                         transaction_id UUID, approved_at TIMESTAMP);
```

### 2.3 Guardrail Enforcement Logic

**Guardrail 1: Unresolved Variance Blocks Writes**

```
Before ANY write to ledger/loan/identity:
1. reconciliation-service.getVariance(group_id)
2. If variance ≠ 0:
   → Return 409 Conflict
   → Message: "Pool variance unresolved: {amount}. Reconcile before proceeding."
3. If variance = 0:
   → Write proceeds
```

**Guardrail 2: No Negative Pool Disbursement**

```
Before LOAN_DISBURSEMENT or REPAYMENT write:
1. ledger-service.getBalance(group_id)
2. projected_balance = balance - transaction_amount
3. If projected_balance < 0:
   a. Check if ApprovedOverride exists for this transaction
   b. If no override:
      → Return 422 Unprocessable Entity
      → Message: "Disbursement would take pool negative. Request override (TREASURER only)."
   c. If override present:
      → Verify TREASURER role
      → Log override (approver_id, reason, timestamp)
      → Allow write
4. If projected_balance >= 0:
   → Write proceeds
```

### 2.4 Event Emissions (Tier 1 → Tier 2)

**TransactionPosted**
- Emitted by: ledger-service (every transaction)
- Fields: transaction_id, group_id, member_id, amount, type, posted_at
- Consumed by: analytics-service (update per_member_summary, pipeline), notification-service (optional escalation)
- Topic: `ledger.transaction.posted`

**LoanStatusChanged**
- Emitted by: loan-service (when status transitions)
- Fields: loan_id, group_id, borrower_id, old_status, new_status, effective_date
- Consumed by: notification-service (send LOAN_OVERDUE alert if new_status = OVERDUE)
- Topic: `loan.status.changed`

**ReconciliationEvent**
- Emitted by: reconciliation-service (on variance check)
- Fields: cycle_id, group_id, variance, status, resolved_at
- Consumed by: analytics-service (variance_history update), notification-service (alert if unresolved)
- Topic: `reconciliation.event`

---

## 3. Tier 2: Async Read Services (Eventually Consistent, Denormalized)

### 3.1 analytics-service

**Purpose:** Compute dashboards, reports, and per-member analytics without burdening Tier 1.

**Event Consumers:**
- `TransactionPosted` → update per_member_summary, requested_vs_disbursed_pipeline
- `LoanStatusChanged` → update arrears dashboard, ageing report
- `ReconciliationEvent` → update variance_history

**Denormalized Read Models (PostgreSQL, analytics schema):**

```sql
per_member_summary (refreshed per TransactionPosted event)
├─ member_id, group_id
├─ total_contributed, total_repaid, total_interest_paid
├─ active_loan_count, overdue_loan_count, total_overdue_amount
├─ share_percentage (= total_contributed / pool_balance)
├─ estimated_share_out (= share_percentage × available_pool)
└─ last_updated_at

arrears (refreshed per LoanStatusChanged event)
├─ loan_id, borrower_id, principal, days_overdue, amount_due
├─ cycles_overdue, penalty_amount, last_payment_date
└─ created_at

loan_ageing (bucketed, refreshed nightly)
├─ group_id, overdue_bucket ('0-30', '30-60', '60-90', '90+')
├─ loan_count, total_principal, total_amount_due
└─ as_of_date

requested_vs_disbursed_pipeline (monthly aggregation)
├─ group_id, month, status_breakdown
├─ requested_count, requested_amount
├─ approved_count, approved_amount
├─ disbursed_count, disbursed_amount
├─ repaid_count, repaid_amount
└─ as_of_date

variance_history (refreshed per ReconciliationEvent)
├─ cycle_id, variance, status, resolved_at
└─ as_of_date
```

**APIs (Read-Only):**
- `GET /analytics/per-member?group_id=X` → [ { member_id, contributed, share_out, ... } ]
- `GET /analytics/arrears?group_id=X` → [ { loan_id, days_overdue, amount_due, ... } ]
- `GET /analytics/ageing?group_id=X&bucket=60-90` → { loan_count, total_amount_due, ... }
- `GET /analytics/pipeline?group_id=X&month=2026-06` → { requested, disbursed, repaid, ... }
- `GET /analytics/variance-history?group_id=X&start_date=Y&end_date=Z` → [ { variance, status, ... } ]
- `GET /reports/excel?group_id=X&report_type=arrears` → Excel/PDF file

**Event Handler Logic:**
- On TransactionPosted: update per_member_summary (increment contributed, repaid, interest_paid as appropriate)
- On LoanStatusChanged (OVERDUE): insert into arrears, update loan_ageing buckets
- On ReconciliationEvent: append to variance_history

### 3.2 notification-service

**Purpose:** Detect overdue loans and send due/overdue alerts to members.

**Event Consumers:**
- `LoanStatusChanged` (status = OVERDUE) → send LOAN_OVERDUE push
- `TransactionPosted` (type = REPAYMENT) → check if loan now ACTIVE, send LOAN_REMEDIED alert
- `ReconciliationEvent` (status = UNRESOLVED) → send urgent variance alert to TREASURER

**Denormalized Models (PostgreSQL, notification schema):**

```sql
notification_log
├─ id UUID PRIMARY KEY
├─ recipient_id UUID, notification_type VARCHAR
├─ group_id UUID, loan_id UUID (if relevant)
├─ subject, body, status ('QUEUED', 'SENT', 'FAILED', 'DELIVERED')
├─ channel ('PUSH', 'EMAIL', 'SMS')
├─ sent_at, delivered_at, created_at

notification_preferences
├─ member_id UUID PRIMARY KEY
├─ group_id UUID
├─ push_enabled, email_enabled, sms_enabled BOOLEAN
├─ push_token (FCM), email_address, phone_number
├─ updated_at

overdue_alerts (cache to avoid re-sending)
├─ loan_id UUID PRIMARY KEY
├─ last_alert_sent_at TIMESTAMP
├─ alert_count INT
```

**APIs:**
- `POST /notifications/preferences` — member updates own preferences
- `GET /notifications/preferences?member_id=X`
- `GET /notifications/log?member_id=X&limit=20` — recent notifications
- `POST /notifications/retry?id=X` — manual retry for failed notification

**Event Handler Logic:**
- On LoanStatusChanged (OVERDUE):
  - Query notification_preferences (member opted in?)
  - Queue notification: type=LOAN_OVERDUE, recipient=borrower
  - Send push (FCM), email (SMTP), SMS (Twilio)
  - Log in notification_log
- On TransactionPosted (REPAYMENT):
  - Query loan status: if was OVERDUE now ACTIVE → send LOAN_REMEDIED alert
- On ReconciliationEvent (UNRESOLVED):
  - Query TREASURER role members
  - Send urgent email/push: "Pool variance unresolved. Reconcile immediately."

---

## 4. BFF (Backend-for-Frontend) — Gateway Service

### 4.1 Routing Profiles

**web-bff** (React SPA, desktop-optimized):
- Full payloads, nested objects, heavy reporting routes
- Routes: `/api/web/*`
- Example: `GET /api/web/members` → include all details, balance, loans per member

**mobile-bff** (React Native, lightweight):
- Aggregated endpoints, fewer round-trips, mobile-friendly payloads
- Routes: `/api/mobile/*`
- Example: `GET /api/mobile/dashboard` → single call returns summary + recent txns + alerts

### 4.2 Key Routes

```
Web BFF:
├─ GET /api/web/members → full member list with balances
├─ GET /api/web/members/{id} → full member profile + txn history
├─ POST /api/web/ledger → post transaction (calls reconciliation-service guards)
├─ GET /api/web/ledger → full txn journal (paginated)
├─ POST /api/web/loans → create loan
├─ PATCH /api/web/loans/{id}/repay → record repayment
├─ GET /api/web/reconciliation → current variance, history
├─ POST /api/web/reconciliation/sync → sync M-Koba balance
├─ POST /api/web/overrides → TREASURER approves override
├─ GET /api/web/analytics/* → dashboards, per-member, arrears, ageing, pipeline
├─ GET /api/web/reports/excel?type=X → Excel/PDF export
└─ GET /api/web/health → service health

Mobile BFF:
├─ GET /api/mobile/dashboard → aggregated summary (balance, alerts, recent txns, my loans)
├─ POST /api/mobile/transactions → contribute/repay (offline-queue compatible)
├─ GET /api/mobile/transactions → recent txns (paginated)
├─ GET /api/mobile/loans → my active loans only
├─ PATCH /api/mobile/loans/{id}/repay → record repayment
├─ GET /api/mobile/notifications → recent alerts (paginated)
├─ POST /api/mobile/notifications/{id}/read → mark as read
├─ PATCH /api/mobile/profile → update preferences
└─ GET /api/mobile/health → health

Shared Auth:
├─ POST /api/auth/login → initiate OAuth2 flow
├─ GET /api/auth/callback → OAuth2 callback (Keycloak)
├─ POST /api/auth/refresh → refresh access token
├─ POST /api/auth/logout → revoke token
└─ GET /api/health → service health (no auth)
```

### 4.3 Resilience Patterns

**Per Downstream Service:**

| Service | Timeout | Retry | Circuit Breaker | Fallback |
|---------|---------|-------|---|----------|
| ledger-service | 5s | 2x | 5 failures, 30s half-open | Cached response or error |
| loan-service | 5s | 2x | 5 failures, 30s half-open | Cached response or error |
| reconciliation-service | 3s | 1x | 3 failures, 10s half-open | 503 (critical path) |
| analytics-service | 10s | 3x | 10 failures, 60s half-open | "Service unavailable" |
| identity-service | 5s | 2x | 5 failures, 30s half-open | Cached response or error |

### 4.4 Security & Authorization

**Role-Based Route Protection:**

| Route | Method | Required Role | Notes |
|-------|--------|---------------|-------|
| POST /ledger | TREASURER, ADMIN | Prevent regular member from posting |
| POST /loans | TREASURER, ADMIN | Only treasurer can create loans |
| PATCH /loans/{id}/waive-penalty | TREASURER, ADMIN | Audit logged |
| POST /reconciliation/sync | TREASURER, ADMIN | Only treasurer can trigger reconciliation |
| POST /overrides | TREASURER, ADMIN | Audit logged |
| GET /members/{id}/txns | Member (own) or TREASURER/ADMIN | Privacy enforcement |

**Token Flow:**
1. Client authenticates with Keycloak (OAuth2 code flow)
2. Keycloak issues access_token (JWT)
3. Client includes `Authorization: Bearer {token}` in requests
4. Gateway validates JWT, extracts roles
5. Gateway enforces method-level authorization
6. Gateway forwards token to downstream services (TokenRelay)
7. Each downstream service validates JWT independently

### 4.5 Correlation ID & Structured Logging

**Per Request:**
1. Gateway generates or receives `X-Correlation-ID` header
2. Adds to request context (MDC)
3. Passes to all downstream service calls
4. All JSON logs include `{ "correlation_id": "uuid", ... }`
5. Kibana can trace entire request path across services

**Kibana Query Example:**
```
correlation_id: "abc-123-def" → shows all logs for single request across all services
```

---

## 5. Frontend: React Web SPA (Release 1)

### 5.1 Architecture

**State Management:**
- Redux Toolkit: auth, user, group, role
- Context API: theme, locale, session, notifications
- Custom hooks: useLedger(), useLoans(), useReconciliation(), useAnalytics()

**Key Pages:**
- LoginPage (OAuth2)
- DashboardPage (overview, quick stats, alerts)
- LedgerPage (transaction journal, virtualized table)
- LoansPage (register, create, repay, ageing view)
- ReconciliationPage (sync variance, override history)
- AnalyticsPage (per-member, arrears, ageing, pipeline, reports)
- SettingsPage (profile, preferences, group rules)

**Styling:**
- Tailwind CSS + custom design tokens
- Responsive (mobile-first, tablet/desktop breakpoints)
- Dark mode support via ThemeContext
- i18n: EN / Kiswahili (EN only for Release 1, SW added in Phase 3)

**Optimization:**
- React.memo (avoid unnecessary re-renders)
- useMemo/useCallback (expensive calculations, stable references)
- List virtualization (1000+ transactions rendered efficiently)
- Code-splitting per route (lazy loading)

**Testing:**
- Unit tests: utilities, custom hooks (Jest)
- Component tests: pages, forms (React Testing Library)
- E2E tests: critical workflows (Cypress)
- Mock API (MSW) for component tests

### 5.2 Critical UX: Reconciliation Guardrails

**Scenario 1: Variance Unresolved**
- DashboardPage shows red alert: "Pool variance unresolved: {amount}"
- User attempts to post transaction
- Error modal: "Reconcile first. Navigate to Reconciliation page."
- User navigates to ReconciliationPage, enters M-Koba balance, clicks "Sync"
- On success: alert closes, dashboard refreshed, user can post transactions again

**Scenario 2: Negative Pool Disbursement**
- User attempts LOAN_DISBURSEMENT 60,000 when pool = 50,000
- Error modal: "Disbursement would take pool negative. Request override (TREASURER only)."
- Modal offers "Request Override" button
- User clicks, enters reason, submits
- If user is TREASURER: override approved immediately, transaction posted, audit logged
- If user is MEMBER: error "Only TREASURER can approve overrides"

**Scenario 3: Loan Overdue**
- LoanStatusChanged event triggers LoanService to set status = OVERDUE
- Notification-service sends push alert to borrower
- LoansPage highlights overdue loan (red badge, "OVERDUE")
- User can view details (days overdue, amount due, penalties due)
- TREASURER can record repayment or waive penalties

---

## 6. Frontend: React Native Mobile (Release 2)

### 6.1 Architecture

**Navigation:** Tab navigator (dashboard, transactions, loans, alerts, profile) + stack navigators per tab.

**Offline-First:**
- SQLite for local queue (pending transactions)
- On reconnect: auto-sync queued txns in order
- Conflict resolution: server rejects out-of-order txns; user sees error and can retry/delete
- Optimistic updates: show balance immediately, sync in background

**Push Notifications:**
- FCM (Firebase Cloud Messaging) integration
- Register token on app launch
- Handle incoming notifications (deep links to loan detail, alert modal)
- Notification log in SQLite

**Performance:**
- Lazy load screens
- Optimize re-renders (PureComponent, React.memo)
- Minimize network requests (aggregated endpoints)
- Monitor battery/data usage

**Testing:**
- Unit tests: offline queue, sync logic (Jest)
- Component tests: screens (React Native Testing Library)
- E2E tests: offline scenarios (Detox)

### 6.2 Offline Sync Workflow

**Online (Normal):**
- User posts contribution → axios posts to API → success → balance updated immediately

**Offline (Captured):**
- User posts contribution → interceptor detects no network → saves to SQLite queue → shows "Saved offline" → balance updated optimistically

**Reconnect (Auto-Sync):**
- App detects network restored → networkContext triggers sync → retry all queued txns in order → mark as SYNCED on success → show "Synced!" toast

**Conflict (Failure):**
- If server rejects (e.g., negative pool now true), mark as FAILED → show modal → user can edit, retry, or delete

---

## 7. Infrastructure & Deployment

### 7.1 Containerisation

**Services:**
- config-service, discovery-service, gateway-service (platform infrastructure)
- identity-group-service, ledger-service, loan-service, reconciliation-service (Tier 1)
- analytics-service, notification-service (Tier 2)
- web-frontend (Nginx serving React SPA)

**Infrastructure:**
- PostgreSQL 16 (one DB, schemas per service)
- Kafka (or RabbitMQ) for event broker
- Keycloak (OIDC provider)
- Elasticsearch, Logstash, Kibana (ELK stack)
- Prometheus (optional, for metrics)

**Per Service:**
- Base: openjdk:21-slim (Spring Boot services), nginx:alpine (web)
- Healthcheck: `/actuator/health` or equivalent
- Environment: DATABASE_URL, CONFIG_SERVER_URL, KEYCLOAK_URL, KAFKA_BOOTSTRAP_SERVERS

### 7.2 Docker Compose (Local Dev)

**File:** `deploy/docker-compose.yml`

Services brought up in dependency order:
1. postgres (foundation)
2. kafka + zookeeper (event broker)
3. keycloak (auth, depends on postgres)
4. config-service, discovery-service (platform)
5. gateway-service (BFF, depends on discovery, keycloak)
6. All Tier 1 services (identity, ledger, loan, reconciliation)
7. All Tier 2 services (analytics, notification)
8. elasticsearch, logstash, kibana (ELK)
9. web-frontend (React SPA)

**One-Command Startup:**
```bash
docker-compose -f deploy/docker-compose.yml -f deploy/docker-compose.override.yml up -d
```

**Seed Data:**
- 12 members (treasurer1, member1–member11)
- 5 loans (various statuses)
- 50 sample transactions
- Keycloak realm with dev users/clients

### 7.3 Keycloak Configuration

**Realm:** kobatrust

**Roles:**
- TREASURER (write reconciliation, approve overrides, create loans)
- MEMBER (read own, limited write)
- ADMIN (full access)

**Clients:**
- web (public, redirects: http://localhost:3000/*)
- mobile (public, redirects: org.kobatrust.app://callback)
- gateway (confidential, service account enabled)

**Realm Export:** `deploy/keycloak/realm-export.json` (auto-imported on first run)

---

## 8. Testing Strategy (Comprehensive Guardrail-Focused)

### 8.1 Test Pyramid

```
        /\
       /  \
      / E2E \         Cypress (web), Detox (mobile)
     /        \       - Workflows, user journeys
    /          \
   /____________\
  /              \
 / Integration &  \    Service-to-service, contracts
/   Contract      \   - Ledger ↔ Reconciliation ↔ Loan
/      Tests       \  - Event flow
/____________________\
/                    \
/   Slice/Unit Tests  \  In-memory DB, domain logic
/   (Fast, Isolated)   \ - Per service
/______________________\
```

### 8.2 Unit Tests (Per Service)

**ledger-service (Critical):**
- testPostTransaction_Success() → balance updated
- testPostTransaction_VarianceUnresolved() → error 409
- testPostTransaction_NegativePoolWithoutOverride() → error 422
- testCalculateBalance_ExactMatch_KnownInput() ← **CRITICAL**
- testCalculateBalance_MultipleTransactions_SumCorrect()

**reconciliation-service (Critical Guardrails):**
- testGuardrail1_VarianceMustResolveBeforeWrites() → 409 Conflict
- testGuardrail2_NegativePoolRejected() → 422 Unprocessable Entity
- testGuardrail2b_NegativePoolWithApprovedOverride_Allowed() → 200 OK, audit logged
- testGuardrail3_VarianceZero_WritesAllowed() → 200 OK

**loan-service:**
- testAccrueInterest_30DaysCycle() → 5% interest added
- testAccrueInterest_ExactMatch_KnownInput() ← **CRITICAL**
- testLoanBecamesOverdue_EndDatePassed()
- testWaivePenalty_AuditLogged()

**Coverage Target:** >80% on core domain; 100% on reconciliation logic

### 8.3 Integration Tests

**LedgerReconciliationIntegration:**
- Scenario: Post transaction → ledger calls reconciliation (sync HTTP) → checks variance → checks negative pool → posts transaction → emits event → analytics receives event

**EventFlowIntegration:**
- Tier 1 posts transaction → Kafka routes event → analytics-service receives → denormalized view updated → queryable within 1–2s

**Contract Tests (Pact):**
- Gateway ↔ ledger-service: GET /balance contract
- Gateway ↔ reconciliation-service: POST /check-variance contract

### 8.4 Component Tests (React)

**DashboardPage:**
- Balance widget renders
- Alerts show if variance unresolved
- Post transaction button opens modal
- Modal submit calls API

**ReconciliationPage:**
- Variance displays
- Input M-Koba balance
- Click "Sync" calls API
- On success: variance = 0, celebration
- On failure: error message

### 8.5 E2E Tests (Cypress Web, Detox Mobile)

**Web:**
- testReconcileTo Zero() — sync variance, verify writes allowed
- testRejectNegativePoolWithoutOverride() — disbursement 60k on 50k pool → error
- testApproveOverride() — TREASURER approves override → transaction posts
- testLoanAgeingTracker() — overdue loan shows days overdue, alert sent

**Mobile:**
- testOfflineCaptureSyncOnline() — capture txn offline, sync when online
- testPushNotification() — receive overdue alert, navigate to loan

### 8.6 Coverage Requirements

**Release 1:** Unit >80%, Integration 100% critical paths, E2E 20+ workflows, Reconciliation logic 100%

**Release 2:** Unit >80% offline queue, E2E 10+ offline scenarios

---

## 9. Execution Plan (7 Phases, 24 Weeks)

### 9.1 Phase 0: Validation & Data Model (Weeks 1–2)

**Deliverables:**
1. Workbook importer (CLI, Apache POI, parse WTF.xlsx)
2. Reconciliation validator (reproduce variance −310,000)
3. ERD (canonical data model)
4. Phase 0 gate report (data model approved)

**Effort:** 1 dev, 2 weeks

**Gate:** Data model canonical? YES → proceed

---

### 9.2 Phase 1: Architecture & Design (Weeks 3–4)

**Deliverables:**
1. Scaffold from piomin template (7 services)
2. OpenAPI contracts (per service + BFF)
3. C4 diagrams (Mermaid)
4. ADRs (5 key decisions)
5. Security model (Keycloak, roles, authorization matrix)
6. Observability design (logging, metrics)
7. Design system (tokens, components)
8. Keycloak realm export

**Effort:** 1–2 devs, 2 weeks

**Gate:** OpenAPI contracts locked? Architecture docs complete? YES → proceed

---

### 9.3 Phase 2: Core MVP (Weeks 5–8)

**Deliverables:**
1. Tier 1 services (identity, ledger, loan, reconciliation) with guardrails
2. React web shell (login, dashboard, ledger, loans, reconciliation)
3. Docker Compose (full stack, seed data, one-command startup)
4. Tests: 60+ unit tests (critical guardrails), E2E Cypress (5 core workflows)

**Effort:** 2–3 devs, 4 weeks

**Gate:** All reconciliation guardrails pass tests? Running balance matches hand calculation? YES → proceed

---

### 9.4 Phase 3: Analytics & Reporting (Weeks 9–12)

**Deliverables:**
1. Tier 2 services (analytics, notification)
2. Denormalized views (per-member, arrears, ageing, pipeline)
3. React analytics/reports pages (dashboards, exports)
4. i18n (EN + Kiswahili)
5. ELK integration (Kibana dashboard)

**Effort:** 2–3 devs, 4 weeks

**Gate:** Analytics lag <2s? Notifications sent within 5s? YES → proceed

---

### 9.5 Phase 4: Web Pilot (Weeks 13–14)

**Deliverables:**
1. Parallel run (KobaTrust app + Excel, side-by-side)
2. Weekly reconciliation
3. Bug fixes + hardening
4. Pilot report (app matches Excel, zero discrepancies)

**Effort:** 1 dev (support) + group UAT, 2 weeks

**Gate:** App balance = Excel balance ±0? All guardrails working? YES → proceed

---

### 9.6 Phase 5: Release 1 Go-Live (Weeks 15–16)

**Deliverables:**
1. Production deployment
2. Backup/disaster recovery
3. 12-member training
4. Runbooks (operations, troubleshooting)
5. Cutover (stop Excel, start KobaTrust)
6. Post-launch support (Week 16)

**Effort:** 1–2 devs, 1 week (deploy) + 1 week (support)

**Gate:** Release 1 live, 12 members using daily, zero critical bugs after 1 week? YES → proceed to Phase 6

---

### 9.7 Phase 6: Mobile Client (Weeks 17–22) [Parallel to Phase 5]

**Deliverables:**
1. React Native app (tab navigator, offline queue, FCM)
2. Detox E2E tests (offline scenarios)
3. TestFlight/Google Play beta
4. 5–10 beta testers

**Effort:** 1–2 devs, 6 weeks

---

### 9.8 Phase 7: Release 2 Go-Live (Weeks 23–24)

**Deliverables:**
1. Mobile app pilot (field testing, feedback)
2. App Store + Google Play release (phased rollout: 5% → 25% → 100%)
3. Post-launch support (Week 24)

**Effort:** 1 dev (support) + group UAT, 2 weeks

---

### 9.9 Summary

```
Week  Phase                      Effort       Status
────────────────────────────────────────────────────
1–2   Phase 0: Validation        1 dev        ✓ Gate
3–4   Phase 1: Architecture      1–2 devs     ✓ Gate
5–8   Phase 2: Core MVP          2–3 devs     ✓ Gate
9–12  Phase 3: Analytics         2–3 devs     ✓ Gate
13–14 Phase 4: Web Pilot         1 dev + UAT  ✓ Gate
15–16 Phase 5: Release 1         1–2 devs     ✓ LIVE
17–22 Phase 6: Mobile (||)       1–2 devs     ✓ Beta
23–24 Phase 7: Release 2         1 dev + UAT  ✓ LIVE
────────────────────────────────────────────────────
Total: 24 weeks, 1–3 devs average
```

**Effort Summary:**
- Phase 0–1: 5 dev-weeks (design)
- Phase 2–3: 28 dev-weeks (build)
- Phase 4–5: 4 dev-weeks (pilot + support)
- Phase 6–7: 14 dev-weeks (mobile)
- **Total: ~51 dev-weeks** (~13 weeks at 3-dev team, or 26 weeks at 1 dev)

---

## 10. Risk Mitigation

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|-----------|
| Reconciliation logic bugs | Medium | Critical | 100% test coverage on guardrails; property-based tests; code review |
| Negative pool edge cases slip | Medium | Critical | Exhaustive E2E tests; manual UAT; guardrail coverage 100% |
| Keycloak misconfiguration | Low | High | Test realm in Docker; manual failover doc; runbook |
| Event broker (Kafka) state loss | Low | Medium | Event replay from history; rebuild-analytics script; monitoring |
| Performance regression on 1000+ txns | Low | Medium | Benchmark queries; indexes on ledger(group_id, posted_at) |
| User resistance to new system | Medium | Medium | Parallel run (Phase 4); training; support |
| Mobile offline sync conflicts | Low | Medium | Sequence pending txns; server rejects out-of-order; log conflicts |
| Data loss during pilot | Low | Critical | Automated backups; test restore weekly; DR runbook; PITR |

---

## 11. Quality Gates

**Per Phase:**

- **Phase 0 → 1:** Data model approved
- **Phase 1 → 2:** OpenAPI contracts locked, architecture docs complete
- **Phase 2 → 3:** Reconciliation guardrails pass tests, running balance correct
- **Phase 3 → 4:** Analytics lag <2s, notifications sent <5s
- **Phase 4 → 5:** App balance = Excel ±0, all guardrails working
- **Phase 5 → 6:** Release 1 live, zero critical bugs after 1 week
- **Phase 6 → 7:** Mobile app beta stable, offline-sync working
- **Release 2:** App live, zero critical crashes after 1 week

---

## 12. Assumptions & Confirmations Needed

**Before Scaffolding, Confirm:**

1. **Product Name & Package Base:** `tz.co.kobatrust` (or override)
2. **piomin Template Version:** Exact tag/commit + Spring Boot 3.x versions
3. **Data Stack:** PostgreSQL + R2DBC confirmed; Flyway migration approach accepted
4. **Keycloak Design:** Roles (TREASURER, MEMBER, ADMIN) matrix confirmed
5. **Domain Rules (from Roadmap v0.2):**
   - Interest: 5%/month, cycle-based (30 days) ✓
   - Penalties: waivable with approval ✓
   - Cycle length & share-out formula
   - Authorized approvers for disbursement/override
6. **Scope Boundary:** Analytics/system-of-record only, no money movement ✓

---

## 13. Non-Functional Requirements

| Requirement | Target | Notes |
|-------------|--------|-------|
| API Latency (p99) | <200ms | Excludes analytics reports |
| Report Generation | <5s | Excel/PDF export |
| Availability | 99.5% (Phase 5+) | During parallel run, higher tolerance |
| Recovery Time | <1 hour | Backup restore tested weekly |
| Data Consistency | Zero variance | Reconciliation guardrail enforced |
| Audit Trail | 100% transaction logged | Correlation ID traces all changes |
| Encryption | TLS in transit, at rest | PostgreSQL encrypted, secrets in env |
| Scalability | 1000+ transactions | Supports future growth |

---

## 14. Success Criteria

- ✓ Release 1 (web) live, 12 members using daily, zero critical bugs
- ✓ Release 2 (mobile) live on App Store + Google Play, phased rollout complete
- ✓ Reconciliation guardrails proven: variance always resolves to zero, no negative pool disbursements without override
- ✓ All transactions traced end-to-end (correlation ID, audit log)
- ✓ Observability: Kibana dashboards show all key metrics, alerts on errors
- ✓ Performance: sub-1-second API responses, reports <5s

---

## Appendix A: Key Files & Documents

- `/docs` — C4 models, ADRs, OpenAPI specs, ERD, runbooks, Kibana dashboards
- `/docs/superpowers/specs/2026-06-26-kobatrust-comprehensive-design.md` — this document
- `CLAUDE.md` — developer guide
- `KobaTrust_ClaudeCode_MetaPrompt.md` — original specification
- `docker-compose.yml` — local dev setup
- `Dockerfile` per service — containerization

---

## Appendix B: Glossary

- **Book Balance:** Sum of all transactions in ledger (system source of truth)
- **M-Koba Balance:** External pool balance (what's actually in the bank)
- **Variance:** Book - M-Koba (should be zero after reconciliation)
- **Running Balance:** Denormalized pool balance (computed from transactions)
- **Overdue:** Loan past end_date
- **Ageing:** Days past end_date (0–30, 30–60, 60+)
- **Interest Cycle:** 30-day period (disbursement date + multiples of 30)
- **Share-Out:** Member's projected payout (share_percentage × available pool)
- **Reconciliation Cycle:** One variance check (M-Koba ingest + computation)
- **Approved Override:** TREASURER waiver for negative pool or variance (audit logged)

---

**Document Status:** Ready for User Review

**Next Step:** User reviews spec; if approved → invoke writing-plans skill for implementation plan
