# KobaTrust C4 Architecture Model

## Level 1: System Context

```
┌──────────────────────────────────────────────┐
│           External Systems                    │
│  ┌──────────────┐        ┌────────────────┐  │
│  │  M-Koba      │        │  Keycloak      │  │
│  │ (M-Pesa)     │        │  (Auth)        │  │
│  └──────────────┘        └────────────────┘  │
└────────────┬──────────────────┬───────────────┘
             │                  │
┌────────────┴──────────────────┴───────────────┐
│         KobaTrust Platform                     │
│  ┌────────────────────────────────────────┐   │
│  │  Web Browser (React)                    │   │
│  │  Mobile App (React Native)              │   │
│  └─────────────────┬──────────────────────┘   │
│                    │                          │
│  ┌────────────────▼──────────────────────┐   │
│  │  Gateway Service (BFF)                │   │
│  │  OAuth2 relay, routing, resilience    │   │
│  └─────────────────┬──────────────────────┘   │
│                    │                          │
│  ┌────────────────▼──────────────────────┐   │
│  │  Tier 1: Core Microservices           │   │
│  │  (ACID, strong consistency)            │   │
│  └────────────────────────────────────────┘   │
│                                               │
│  ┌────────────────────────────────────────┐   │
│  │  Tier 2: Analytics Read Services       │   │
│  │  (Async, eventually consistent)         │   │
│  └────────────────────────────────────────┘   │
└────────────────────────────────────────────────┘
```

## Level 2: Container Diagram

```
Web/Mobile (Client)
       │
       ├─→ [Gateway Service:8080]
       │   OAuth2 relay, rate limiting, routing
       │
       ├─→ [Config Service:8888] (pulls config)
       │
       └─→ [Discovery Service:8761] (Eureka)

Tier 1 Services (ACID):
  [Identity-Group Service:8081]
  [Ledger Service:8082]
  [Loan Service:8083]
  [Reconciliation Service:8084]
  │
  └─→ [PostgreSQL:5432] (1 database, 1 schema per service)

Tier 2 Services (Async):
  [Analytics Service:8085]
  [Notification Service:8086]
  │
  └─→ [Kafka:9092] (event streaming)
  │
  └─→ [PostgreSQL] (denormalized views)

Auth:
  [Keycloak:8080] (OIDC realm, TREASURER/MEMBER/ADMIN roles)
```

## Level 3: Tier 1 Service Components

### Identity-Group Service

```
API Controller (createMember, listGroups)
       │
       ▼
Application Use Cases (CreateMemberUseCase, AssignRoleUseCase)
       │
       ▼
Domain Aggregates (Member, Group, GroupRole)
       │
       ▼
Repositories (MemberRepository, GroupRepository)
       │
       ▼
Infrastructure Persistence (R2DBC, PostgreSQL)
```

### Ledger Service (System of Record)

```
API Controller (postTransaction, getBalance, getVariance)
       │
       ▼
Application Use Cases
  - PostTransactionUseCase (checks reconciliation guardrails)
  - GetBalanceUseCase
       │
       ▼
Domain Aggregates (Transaction, RunningBalance)
       │
       ▼
Service Dependencies
  - ReconciliationService (checkVariance, checkNegativePool)
       │
       ▼
Repositories (TransactionRepository)
       │
       ▼
Infrastructure Persistence (R2DBC, PostgreSQL)
       │
       ▼
Event Publisher (Kafka) → analytics-service, notification-service
```

### Loan Service

```
API Controller (createLoan, recordRepayment, accrueInterest)
       │
       ▼
Application Use Cases (CreateLoanUseCase, AccrueInterestUseCase)
       │
       ▼
Domain Aggregates (Loan with interest accrual, penalty logic)
       │
       ▼
Service Dependencies
  - ReconciliationService (checkNegativePool for disbursements)
  - InterestCalculationService (domain service, stateless)
       │
       ▼
Repositories (LoanRepository, InterestAccrualRepository)
       │
       ▼
Infrastructure Persistence (R2DBC, PostgreSQL)
       │
       ▼
Event Publisher (Kafka) → ledger-service (for interest/penalty posting)
                        → analytics-service, notification-service
```

### Reconciliation Service (Guardrail)

```
API Endpoints (sync reconciliation, check variance, approve override)
       │
       ▼
Domain Aggregates (ReconciliationCycle, ApprovedOverride)
       │
       ▼
Repositories (CycleRepository, OverrideRepository)
       │
       ▼
Infrastructure Persistence (R2DBC, PostgreSQL)
       │
       ▼
Called by: ledger-service, loan-service (before writes)
Publishes events to: analytics-service, notification-service
```

## Level 4: Dependency Matrix

| Service | Depends On | Called By |
|---------|-----------|-----------|
| identity-group-service | none | gateway (role assignment) |
| ledger-service | reconciliation-service | gateway |
| loan-service | reconciliation-service | gateway |
| reconciliation-service | none | ledger-service, loan-service |
| analytics-service | [Kafka events] | (no sync calls) |
| notification-service | [Kafka events] | (no sync calls) |
| gateway | all services | web/mobile |
