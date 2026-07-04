# Phase 4 Web Pilot Design

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deliver a React SPA web pilot for KobaTrust with dual dashboards (treasurer/member), Excel reconciliation workflow, and analytics exports—enabling zero-variance reconciliation and group fund management via the web.

**Architecture:** Hybrid integration pattern—React consumes analytics-service directly for read-only dashboard data; gateway-service (BFF) orchestrates stateful Excel reconciliation workflows. Role-based segregation: Treasurer/Admin access group-level dashboards + Excel upload; Members access personal portfolio only.

**Tech Stack:** React 18, Material-UI, Redux Toolkit, React Query, Playwright E2E tests. Backend: Spring Cloud Gateway (BFF), analytics-service, reconciliation-service. All services reactive (WebFlux), OAuth2/Keycloak protected, observable (structured logs, Prometheus metrics).

---

## 1. High-Level Architecture

### Integration Pattern: Hybrid

```
┌─────────────────────────────────────────────────────────────┐
│  React SPA (Material-UI)                                    │
│  ├─ Treasurer Dashboard (TREASURER/ADMIN)                   │
│  │  ├─ Loan Funnel view                                     │
│  │  ├─ Arrears Analysis view                                │
│  │  ├─ Member Attribution view                              │
│  │  ├─ Share-out Projection view                            │
│  │  └─ Excel Reconciliation view                            │
│  │                                                           │
│  └─ Member Dashboard (MEMBER)                               │
│     ├─ Personal Portfolio view                              │
│     ├─ My Loans view                                        │
│     ├─ Transaction History view                             │
│     └─ My Share-out view                                    │
└────────┬─────────────────────────────────────────────────────┘
         │
    ┌────┴────────────────────────────────────────────────────┐
    │                                                           │
    ▼ (Read-only analytics queries)          ▼ (Reconciliation state machine)
┌──────────────────────────┐      ┌──────────────────────────────┐
│  Analytics Service       │      │  Gateway-Service (BFF)       │
│  (Port 8085)             │      │  (Port 8080)                 │
│                          │      │                              │
│  /api/analytics/groups/  │      │  POST /api/reconcile/upload  │
│    {groupId}/funnel      │      │  POST /api/reconcile/match   │
│    {groupId}/arrears     │      │  POST /api/reconcile/resolve │
│    {groupId}/attribution │      │  GET /api/reconcile/audit    │
│    {groupId}/projection  │      └────────────────────────────┐
└──────────────────────────┘                                   │
                                    ┌───────────────────────────┘
                                    │
                                    ▼
                           ┌──────────────────────────────┐
                           │ Reconciliation Service       │
                           │ (Port 8084)                  │
                           │                              │
                           │ Variance resolution logic    │
                           │ Audit trail persistence      │
                           └──────────────────────────────┘
```

**Data Flow:**
1. Treasurer uploads Excel → BFF receives file, parses, sends to reconciliation-service
2. Reconciliation-service matches transactions against ledger-service + loan-service data
3. BFF coordinates variance resolution (treasurer reviews and approves decisions)
4. All decisions logged to audit trail
5. React polls BFF for reconciliation status + results
6. Dashboard queries hit analytics-service directly (cached, 5-min TTL)

---

## 2. React Component Structure & State Management

### Folder Organization (Feature-Based)

```
web/
├── src/
│   ├── app/
│   │   ├── store.ts                    # Redux store config (auth, treasurer, member slices)
│   │   ├── api/
│   │   │   ├── analyticsApi.ts         # Analytics service REST client
│   │   │   ├── reconciliationApi.ts    # BFF reconciliation endpoints
│   │   │   └── authApi.ts              # Keycloak OIDC integration
│   │   │
│   │   ├── features/
│   │   │   ├── auth/                   # Login, role-based routing, ProtectedRoute
│   │   │   │   ├── AuthContext.tsx
│   │   │   │   └── ProtectedRoute.tsx
│   │   │   │
│   │   │   ├── treasurer/
│   │   │   │   ├── dashboards/
│   │   │   │   │   ├── FunnelDashboard.tsx
│   │   │   │   │   ├── ArrearsDashboard.tsx
│   │   │   │   │   ├── AttributionDashboard.tsx
│   │   │   │   │   ├── ProjectionDashboard.tsx
│   │   │   │   │   └── ExcelReconciliation.tsx
│   │   │   │   ├── store/               # Treasurer Redux slices (filters, reconciliationStatus)
│   │   │   │   └── hooks/
│   │   │   │       ├── useFunnelData.ts
│   │   │   │       ├── useArrearsData.ts
│   │   │   │       ├── useAttributionData.ts
│   │   │   │       ├── useProjectionData.ts
│   │   │   │       ├── useReconciliation.ts
│   │   │   │       └── useExcelUpload.ts
│   │   │   │
│   │   │   └── member/
│   │   │       ├── dashboards/
│   │   │       │   ├── PortfolioDashboard.tsx
│   │   │       │   ├── MyLoans.tsx
│   │   │       │   ├── TransactionHistory.tsx
│   │   │       │   └── ShareOutProjection.tsx
│   │   │       ├── store/               # Member Redux slices (selectedPeriod, myLoanFilter)
│   │   │       └── hooks/
│   │   │           ├── useMyPortfolio.ts
│   │   │           ├── useMyLoans.ts
│   │   │           └── useMyTransactions.ts
│   │   │
│   │   ├── components/
│   │   │   ├── theme.ts                # Material-UI theme + KobaTrust design tokens
│   │   │   ├── tables/
│   │   │   │   ├── FinancialTable.tsx   # Dense, sortable, virtual-scrolled table
│   │   │   │   ├── TransactionTable.tsx
│   │   │   │   └── ReconciliationTable.tsx
│   │   │   ├── charts/
│   │   │   │   ├── FunnelChart.tsx      # Waterfall showing request → approval → disbursement
│   │   │   │   └── BalanceTrendChart.tsx
│   │   │   ├── forms/
│   │   │   │   └── ExcelUploadForm.tsx  # Drag-and-drop + file browser
│   │   │   └── common/
│   │   │       ├── BalanceCard.tsx      # Summary card (amount + status)
│   │   │       └── CurrencyFormatter.tsx # TZS-aware formatting
│   │   │
│   │   └── App.tsx                     # Root router, role-based layout routing
│   │
│   └── index.tsx
│
├── public/
├── package.json
└── tsconfig.json
```

### Redux Slices

```typescript
// Redux shape:
{
  auth: {
    user: { id, email, name, role: 'TREASURER' | 'MEMBER' | 'ADMIN' },
    groupId: UUID,
    token: string,
    isAuthenticated: boolean
  },
  treasurer: {
    funnel: { requestedCount, requestedAmount, ... },
    funnel_loading: boolean,
    funnel_error: null | Error,
    
    arrears: { totalOverdue, memberArrears: [...] },
    arrears_loading: boolean,
    
    reconciliation: {
      status: 'IDLE' | 'PARSING' | 'MATCHING' | 'VARIANCE_RESOLUTION' | 'AUDIT_LOG',
      reconciliationId: UUID | null,
      progress: 0-100,
      matchedCount: number,
      unmatchedExcel: Transaction[],
      unmatchedSystem: Transaction[],
      variance: Money,
      interestDiscrepancy: Money
    }
  },
  member: {
    portfolio: { totalContributed, totalBorrowed, currentBalance, ... },
    myLoans: Loan[],
    transactions: Transaction[],
    shareOutProjection: { memberName, contributionPercent, projectedShare }
  }
}
```

### Custom Hooks (Data Access)

```typescript
// useFunnelData: Query + cache
const useFunnelData = (groupId: UUID) => {
  return useQuery({
    queryKey: ['funnel', groupId],
    queryFn: () => analyticsApi.getFunnel(groupId),
    staleTime: 5 * 60 * 1000, // 5-min cache
  });
};

// useReconciliation: Upload + polling
const useReconciliation = (groupId: UUID) => {
  const [reconciliationId, setReconciliationId] = useState<UUID | null>(null);
  
  const uploadExcel = async (file: File) => {
    const { reconciliationId } = await reconciliationApi.uploadExcel(file, groupId);
    setReconciliationId(reconciliationId);
  };
  
  const pollStatus = useQuery({
    queryKey: ['reconciliation', reconciliationId],
    queryFn: () => reconciliationApi.getStatus(reconciliationId!),
    enabled: !!reconciliationId,
    refetchInterval: 1000, // Poll every second
  });
  
  return { uploadExcel, status: pollStatus.data, isLoading: pollStatus.isLoading };
};
```

---

## 3. Dashboard Screens

### Treasurer Dashboards

#### 3.1 Loan Funnel Dashboard
- **Purpose:** Visualize request → approval → disbursement conversion rates
- **Layout:** Summary cards (3 columns: Requested | Approved | Disbursed) + waterfall chart + sortable table
- **Filters:** Date range, member filter, status filter
- **Export:** CSV snapshot of current view
- **Data Source:** analytics-service /funnel endpoint

#### 3.2 Arrears Analysis Dashboard
- **Purpose:** Identify overdue loans and repayment shortfalls per member
- **Layout:** Summary cards (total overdue loans, amount, avg days) + age breakdown badges + sortable table with color-coded urgency
- **Filters:** Sort by days overdue, amount; filter by age cohort
- **Color coding:** 🟢 Current | 🟡 30-60d | 🟠 60-90d | 🔴 90+d
- **Export:** CSV with member details + activity timestamps
- **Data Source:** analytics-service /arrears endpoint

#### 3.3 Member Attribution Dashboard
- **Purpose:** Full financial attribution per member (contributions, loans, interest, penalties, net position)
- **Layout:** Dense sortable table (paginated, virtual scrolled for 100+ members)
- **Filters:** Sort by net position; filter by contribution range
- **Drill-down:** Click member name → detailed transaction ledger
- **Export:** CSV with member breakdown
- **Data Source:** analytics-service /attribution endpoint

#### 3.4 Share-Out Projection Dashboard
- **Purpose:** Calculate and display projected share amounts based on current contributions
- **Layout:** Current pool balance (large display) + per-member projection table (sortable by amount/percentage)
- **Actions:** "Run share-out" button (triggers calculation, shows preview before approval)
- **Export:** CSV with projected shares
- **Data Source:** analytics-service /projection endpoint

#### 3.5 Excel Reconciliation Console
- **Purpose:** Upload Excel ledger, match against system transactions, resolve variances, audit trail
- **State Machine:** UPLOAD → PARSING → MATCHING → VARIANCE_RESOLUTION → AUDIT_LOG
- **Layout:** 5 steps
  1. File upload widget (drag-and-drop + browser)
  2. Progress bar (parsing, matching steps with counts)
  3. Reconciliation results (matched ✓ | unmatched from Excel | unmatched from system)
  4. Variance summary (total variance, interest discrepancy, root causes)
  5. Approval workflow (review decisions, "Approve & Resolve" button)
- **Audit Trail:** View historical reconciliations (who, when, what variance, decisions)
- **Data Source:** BFF /reconcile/* endpoints + reconciliation-service

### Member Dashboards

#### 3.6 Portfolio Overview
- **Purpose:** At-a-glance view of personal financial status
- **Layout:** Summary cards (My Balance, Total Contributed, Total Borrowed, Interest Earned) + 12-month balance trend chart + recent activity feed
- **Data Source:** analytics-service /attribution (member-filtered)

#### 3.7 My Loans
- **Purpose:** List all personal loans with status and repayment progress
- **Layout:** Table (Loan date | Amount | Rate | End date | Days overdue | Status | Amount paid | Amount due)
- **Filters:** Active loans only / show all
- **Status badges:** 🟢 ACTIVE | 🔴 OVERDUE (with days) | ⬜ SETTLED
- **Data Source:** loan-service (called via BFF)

#### 3.8 Transaction History
- **Purpose:** Chronological view of all personal transactions
- **Layout:** Table (Date | Type | Amount | Running balance)
- **Filters:** Date range, transaction type filter
- **Export:** CSV download
- **Data Source:** ledger-service (called via BFF)

#### 3.9 Share-Out Projection
- **Purpose:** Show personal contribution percentage and projected share
- **Layout:** Simple cards (My contribution % | Current pool balance | My projected share in TZS) + context note
- **Data Source:** analytics-service /projection (member-filtered)

---

## 4. Excel Reconciliation Workflow (State Machine)

### Detailed Flow

**UPLOAD** → **PARSING** → **MATCHING** → **VARIANCE_RESOLUTION** → **AUDIT_LOG**

#### Step 1: UPLOAD
- Treasurer drags or selects Excel file
- Frontend validates file type (.xlsx only)
- BFF receives POST /api/reconcile/upload with file + groupId
- Response: `{ reconciliationId: UUID, status: 'PARSING' }`

#### Step 2: PARSING
- BFF extracts rows from Excel
- Normalizes amounts (TZS, removes commas)
- Validates required columns present (Member, Amount, Type, Date)
- Stores parsed data in reconciliation-service
- Status → MATCHING

#### Step 3: MATCHING
- For each Excel row:
  - Query ledger-service: find matching transaction (same date ± 1 day, same member, same amount)
  - If match found: mark as MATCHED (✓ green)
  - If no match: flag as UNMATCHED_EXCEL (red, needs investigation)
- Query ledger-service for all system transactions in same period
- For each system transaction:
  - If not matched to Excel: flag as UNMATCHED_SYSTEM (blue, new entry?)
- Calculate variance: Sum(Excel) - Sum(System) = Total Variance
- Flag interest discrepancy: Compare interest accruals Excel vs system
- Status → VARIANCE_RESOLUTION

#### Step 4: VARIANCE_RESOLUTION
- BFF returns unmatched pairs to React UI
- React displays both lists side-by-side
- For each unmatched pair, treasurer chooses resolution:
  - A) "System is correct, ignore Excel row" (discard Excel entry)
  - B) "Excel is correct, import missing transaction" (create new ledger entry)
  - C) "Manual adjustment: TZS [amount]" (document adjustment)
  - D) "Further investigation needed" (flag for later)
- React collects decisions, sends POST /api/reconcile/resolve/{reconciliationId} with all resolutions
- BFF applies decisions, recalculates variance
- If variance == 0: Status → AUDIT_LOG
- If variance != 0: Treasurer reviews, approves anyway (variance documented)

#### Step 5: AUDIT_LOG
- Record reconciliation:
  - Timestamp
  - Treasurer name (from JWT)
  - Final variance (0 or flagged amount)
  - All matching decisions + notes
  - Any newly imported transactions
- Store in reconciliation-service
- React displays: "Reconciliation saved. Variance: TZS [amount]"
- Audit trail view shows historical reconciliations (clickable for details)

### Business Logic (Pseudocode)

```
POST /api/reconcile/upload (BFF → reconciliation-service)
  - Parse Excel file
  - Extract rows: [{ member, amount, type, date }, ...]
  - Status = PARSING

GET /api/reconcile/status/{reconciliationId} (React polls)
  - If status == MATCHING:
    - Call ledger-service.findTransactions(groupId, startDate, endDate)
    - For each Excel row: findMatch(ledgerTransactions) → matched | unmatched
    - For each ledger transaction: findMatch(excelRows) → matched | unmatched
    - variance = sum(excelAmounts) - sum(ledgerAmounts)
    - Return { status: MATCHING, matchedCount, unmatchedExcel[], unmatchedSystem[], variance }
  - Else return current status + progress

POST /api/reconcile/resolve/{reconciliationId} (React submits decisions)
  - For each decision:
    - If ACCEPT_EXCEL: Create ledger transaction (call ledger-service)
    - If ACCEPT_SYSTEM: Mark unmatched as reviewed
    - If MANUAL_ADJUST: Record adjustment amount
  - Recalculate variance = sum(all amounts after decisions)
  - If variance == 0 OR treasurer approved: Status = AUDIT_LOG
  - Record audit log entry
```

---

## 5. API Contracts

### Analytics Service (Read-Only, Existing)

```typescript
GET /api/analytics/groups/{groupId}/funnel
Response: {
  requestedCount: number,
  requestedAmount: number (cents),
  approvedCount: number,
  approvedAmount: number (cents),
  disbursedCount: number,
  disbursedAmount: number (cents),
  pendingApprovalCount: number,
  pendingApprovalAmount: number (cents),
  declinedCount: number,
  declinedAmount: number (cents)
}

GET /api/analytics/groups/{groupId}/arrears?memberId={memberId}
Response: {
  totalOverdueLoans: number,
  totalOverdueAmount: number (cents),
  memberArrears: [
    {
      memberId: UUID,
      memberName: string,
      overdueLoansCount: number,
      overdueAmount: number (cents),
      daysOverdue: number,
      lastActivityDate: ISO8601
    }
  ],
  averageDaysOverdue: number,
  oldest30Days: number,
  oldest60Days: number,
  oldest90Days: number
}

GET /api/analytics/groups/{groupId}/attribution?memberId={memberId}
Response: {
  groupId: UUID,
  groupName: string,
  memberAttributions: [
    {
      memberId: UUID,
      memberName: string,
      totalContributed: number (cents),
      totalBorrowed: number (cents),
      totalRepaid: number (cents),
      interestEarned: number (cents),
      penaltiesPaid: number (cents),
      currentBalance: number (cents),
      balanceDirection: 'POSITIVE' | 'NEGATIVE'
    }
  ]
}

GET /api/analytics/groups/{groupId}/projection?memberId={memberId}
Response: {
  currentPoolBalance: number (cents),
  memberProjections: [
    {
      memberId: UUID,
      memberName: string,
      totalContributed: number (cents),
      contributionPercentage: number (0-100),
      projectedShare: number (cents)
    }
  ]
}
```

### BFF / Reconciliation Endpoints (NEW)

```typescript
POST /api/reconcile/upload
Request: FormData { file: File, groupId: UUID }
Response: { reconciliationId: UUID, status: 'PARSING' }
Auth: Bearer JWT (TREASURER | ADMIN)

GET /api/reconcile/status/{reconciliationId}
Response: {
  status: 'PARSING' | 'MATCHING' | 'VARIANCE_RESOLUTION' | 'AUDIT_LOG',
  progress: 0-100,
  matchedCount: number,
  unmatchedExcel: [
    { rowId: UUID, member: string, amount: number, type: string, date: ISO8601 }
  ],
  unmatchedSystem: [
    { txnId: UUID, member: string, amount: number, type: string, date: ISO8601 }
  ],
  variance: number (cents),
  interestDiscrepancy: number (cents)
}
Auth: Bearer JWT

POST /api/reconcile/resolve/{reconciliationId}
Request: {
  resolutions: [
    {
      excelRowId: UUID,
      decision: 'ACCEPT_EXCEL' | 'ACCEPT_SYSTEM' | 'MANUAL_ADJUST',
      amount?: number (cents, required if MANUAL_ADJUST),
      note?: string
    }
  ]
}
Response: {
  status: 'AUDIT_LOG',
  finalVariance: number (cents),
  auditTrailId: UUID
}
Auth: Bearer JWT (TREASURER | ADMIN)

GET /api/reconcile/audit/{reconciliationId}
Response: {
  reconciliationDate: ISO8601,
  treasurerName: string,
  finalVariance: number (cents),
  decisions: [
    { excelRowId: UUID, decision: string, amount?: number, note?: string }
  ],
  importedTransactions: [
    { txnId: UUID, member: string, amount: number, type: string, date: ISO8601 }
  ]
}
Auth: Bearer JWT
```

### Export Endpoints (NEW)

```typescript
POST /api/export/dashboard
Request: {
  groupId: UUID,
  format: 'CSV' | 'PDF',
  dashboard: 'FUNNEL' | 'ARREARS' | 'ATTRIBUTION' | 'PROJECTION'
}
Response: Blob (application/octet-stream)
Auth: Bearer JWT (TREASURER | ADMIN)

POST /api/export/transactions
Request: {
  groupId: UUID,
  memberId?: UUID,
  startDate: ISO8601,
  endDate: ISO8601,
  format: 'CSV'
}
Response: Blob (text/csv)
Auth: Bearer JWT (TREASURER | MEMBER based on memberId)
```

---

## 6. Testing Strategy

### Unit Tests (React Components)

```typescript
// tests/features/treasurer/dashboards/FunnelDashboard.test.tsx
- Renders funnel data correctly
- Displays loading state (spinner)
- Handles error state (404 group not found)
- Date filter changes query parameters
- Member filter applies to table
- Export button triggers download

// tests/components/ExcelReconciliation.test.tsx
- File upload widget accepts .xlsx
- Rejects non-Excel files
- Shows progress during parsing/matching
- Displays unmatched transactions
- Resolution decisions update state
- Approve button disabled until all decisions made
```

### Integration Tests (Redux + API Mocks)

```typescript
// tests/integration/treasurer-dashboard.integration.test.tsx
- Redux state updates correctly from analytics-service API
- Switching groups refetches data
- Error handling (503 service down → show error UI)
- Reconciliation status polling works (1-second intervals)
```

### E2E Tests (Full Stack, Docker Compose)

```bash
# playwright.config.ts: http://localhost:3000 (dev server)
# Backend: 11-service Docker Compose stack running

tests/e2e/treasurer-flow.spec.ts
  ✓ Login as treasurer
  ✓ Navigate to Loan Funnel dashboard
  ✓ Verify data matches analytics-service response
  ✓ Export CSV and verify file format
  ✓ Switch to Arrears dashboard
  ✓ Verify member names + overdue amounts

tests/e2e/reconciliation-flow.spec.ts
  ✓ Login as treasurer
  ✓ Navigate to Reconciliation console
  ✓ Upload test Excel file
  ✓ Wait for MATCHING phase
  ✓ Review unmatched transactions
  ✓ Resolve variances (manual approval)
  ✓ Approve reconciliation
  ✓ Verify audit trail recorded
  ✓ Verify variance saved

tests/e2e/member-dashboard.spec.ts
  ✓ Login as member
  ✓ Verify cannot access treasurer endpoints (403)
  ✓ Navigate to My Portfolio
  ✓ Verify personal data only
  ✓ Download My Transactions CSV
  ✓ Verify data is member-filtered
```

### Manual Pilot Testing (Real Data)

**Scenario 1: Reconcile Phase 0 Historical Data**
- Upload actual WANA_Trust_Ledger.xlsx from Phase 0
- System should surface known variance: TZS −310K
- System should flag interest discrepancy: TZS 1.57M
- Treasurer reviews, approves resolution decisions
- Expected: Variance → 0 or documented/flagged

**Scenario 2: Member Portfolio Verification**
- Login as each of 12 members
- Verify personal data accuracy (contributions, loans, balance)
- Verify cannot see other members' details
- Download personal transaction history, spot-check

**Scenario 3: Dashboard Exports**
- Treasurer exports each dashboard (Funnel, Arrears, Attribution, Projection) as CSV
- Verify file format, column headers, data accuracy
- Open in Excel, spot-check totals

---

## 7. Performance & Scalability

### Performance Targets
- Dashboard load: < 2 seconds (analytics-service caches 5 min)
- Excel upload (500 rows): < 30 seconds
- Export CSV: < 5 seconds
- Member login → dashboard visible: < 3 seconds

### Optimization Strategies

**Caching:**
- Analytics-service responses cached (5-min TTL) in React Query
- Redux persists treasury/member state across refreshes

**Virtual Scrolling:**
- Use react-window for tables with 100+ rows (FunnelDashboard, ArrearsDashboard)
- Only render visible rows in viewport

**Code Splitting:**
- Lazy load treasurer vs member dashboards
- `lazy(() => import('./features/treasurer/TreasurerDashboard'))`

**Monitoring:**
- Redux DevTools disabled in production
- React.memo for dense tables to prevent re-renders

**Scaling (Phase 6+):**
- Multiple groups: Add Redis caching for analytics endpoints
- Excel reconciliation (10K+ rows): Implement async queue for matching

---

## 8. Timeline & Parallel Execution

**Phase 4 Breakdown (Weeks 1-5, Parallel Streams):**

**Stream A: Treasurer Dashboard (4 weeks)**
- Week 1: Auth routing + Material-UI theme + FunnelDashboard
- Week 2: ArrearsDashboard + AttributionDashboard
- Week 3: ProjectionDashboard + CSV exports
- Week 4: Integration + E2E tests

**Stream B: Excel Reconciliation (5 weeks)**
- Week 1-2: BFF endpoints + reconciliation-service state machine
- Week 3: React upload UI + live matching display
- Week 4: Variance resolution workflow + audit trail
- Week 5: Testing + manual pilot with Phase 0 data

**Stream C: Member Dashboard (3 weeks)**
- Week 1: Auth role routing + Portfolio overview
- Week 2: My Loans + Transaction History
- Week 3: ShareOutProjection + E2E tests

**Convergence (Week 5-6):**
- Full E2E testing (both dashboards, all roles)
- Manual pilot validation (Phase 0 data reconciliation)
- Performance profiling + optimization
- Keycloak integration + TZS formatting validation
- Release readiness review

---

## 9. Success Criteria (Definition of Done)

- ✅ React SPA builds and runs locally (`npm start`)
- ✅ Treasurer dashboard: All 4 views load < 2s, display accurate data
- ✅ Excel reconciliation: Upload, match, resolve workflow complete; audit trail recorded
- ✅ Member dashboard: Role-gated access, personal data only, no cross-member visibility
- ✅ Exports (CSV): Generated correctly, opens in Excel, column headers correct
- ✅ E2E tests: All flows passing (Playwright against live stack)
- ✅ Manual pilot: Phase 0 data reconciled to zero variance or variance documented
- ✅ Security: Keycloak auth enforced on all endpoints, role-based access verified
- ✅ i18n: UI renders in EN + Kiswahili (KiSwahili)
- ✅ TZS formatting: Currency displays consistently (TZS 500,000.00) across all dashboards
- ✅ Performance: All endpoints < targets (2s dashboards, 30s upload, 5s export)
- ✅ Documentation: README with setup instructions, API contract docs, runbooks
- ✅ No critical security findings: JWT validation, CORS configured, no secrets in code/images

---

## 10. Technology Choices & Rationale

**React 18** — Latest stable; Concurrent rendering support for large dashboards.

**Material-UI** — Pre-built component library accelerates delivery; consistent design system; dense table component (DataGrid) suited for financial data.

**Redux Toolkit** — Simplifies state management for complex treasurer/member state; devtools for debugging; well-known patterns.

**React Query** — Handles server-state caching, polling, invalidation; critical for analytics dashboard refresh rates.

**Playwright** — Cross-platform E2E testing; runs against real backend (no mocking); E2E results are most reliable for reconciliation workflow.

**Spring Cloud Gateway (BFF)** — Already scaffolded in Phase 1; consolidates service calls (analytics, reconciliation, ledger, loan); centralizes auth/logging/metrics.

**Hybrid Architecture** — Analytics queries are read-only and cacheable; Excel reconciliation is stateful; separating concerns (read vs write) simplifies implementation and testing.

---

## 11. Risks & Mitigations

| Risk | Mitigation |
|------|-----------|
| Excel parsing edge cases (encoding, formulas, merged cells) | Use reliable XLSX library (SheetJS); test with Phase 0 actual file; add file validation |
| Large Excel files (10K+ rows) timeout | Implement streaming/chunked parsing; async queue for matching |
| Member data visibility breach | E2E tests verify role-based filtering; code review member query filters |
| Dashboard performance under load | Implement virtual scrolling; add React.memo; cache analytics responses |
| Variance resolution edge cases (duplicate rows, timing) | Comprehensive unit tests for matching logic; manual pilot surfaces issues early |

---

## 12. Dependencies & Assumptions

**Dependencies:**
- Phase 2 services operational (identity-group, ledger, loan, reconciliation, analytics)
- Keycloak realm + clients configured (web, mobile, gateway)
- 11-service Docker Compose stack running locally
- Node.js 18+ installed

**Assumptions:**
- Treasurer reconciles monthly (not real-time)
- Excel format is consistent (Phase 0 template)
- Member count < 500 per group (Phase 4 pilot scope)
- Variance resolution decisions are immediate (not async approval workflow)
- TZS is only currency (no multi-currency support yet)

---

**Status:** Design complete. Ready for implementation planning and phase-based subagent execution.
