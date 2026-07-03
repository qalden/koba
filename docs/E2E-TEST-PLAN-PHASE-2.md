# Phase 2 E2E Test Plan — Mock Scenarios & Validation Procedures

**Scope:** Mock E2E scenarios documenting expected behavior without actual Docker startup  
**Target:** Validate Phase 2 services are ready for production integration testing  
**Prerequisite:** All 4 services compiled and packaged (JAR artifacts verified)

---

## Test Environment Setup

### Assumptions

1. Docker Compose stack will start with proper health checks
2. PostgreSQL initializes schemas from Flyway migrations
3. Eureka discovery registers all services within 30 seconds
4. Keycloak realm is imported and ready for authentication
5. Kafka broker is accessible for future event publishing

### Service Ports (as defined in docker-compose.yml)

| Service | Port | URL |
|---------|------|-----|
| Keycloak | 8080 | http://localhost:8080 |
| identity-group-service | 8081 | http://localhost:8081 |
| ledger-service | 8082 | http://localhost:8082 |
| loan-service | 8083 | http://localhost:8083 |
| reconciliation-service | 8084 | http://localhost:8084 |
| gateway-service (BFF) | [TBD] | http://localhost:[port] |
| Eureka Dashboard | 8761 | http://localhost:8761 |

---

## Phase 1: Service Startup & Health Verification

### Test 1.1: Container Healthchecks

**Objective:** Verify all services respond to healthcheck probes within timeout

**Steps:**
1. Start docker-compose stack
2. Wait 15 seconds for service startup
3. Execute healthcheck for each service:
   ```bash
   curl http://localhost:8081/actuator/health/readiness
   curl http://localhost:8082/actuator/health/readiness
   curl http://localhost:8083/actuator/health/readiness
   curl http://localhost:8084/actuator/health/readiness
   ```

**Expected Results:**
```json
{
  "status": "UP",
  "components": {
    "db": { "status": "UP" },
    "diskSpace": { "status": "UP" },
    "livenessState": { "status": "UP" },
    "readinessState": { "status": "UP" }
  }
}
```

**Pass Criteria:** All 4 services return HTTP 200 with status "UP"

---

### Test 1.2: Eureka Service Discovery

**Objective:** Verify all services register with Eureka discovery

**Steps:**
1. Navigate to Eureka dashboard: http://localhost:8761
2. Verify "Instances currently registered with Eureka"

**Expected Results:**
```
Instances registered:
  - IDENTITY-GROUP-SERVICE (1)
  - LEDGER-SERVICE (1)
  - LOAN-SERVICE (1)
  - RECONCILIATION-SERVICE (1)
  - GATEWAY-SERVICE (1)
  - CONFIG-SERVICE (1)
  - DISCOVERY-SERVICE (1)
```

**Pass Criteria:** All 7 services shown with status "UP"

---

### Test 1.3: OpenAPI Documentation Availability

**Objective:** Verify Swagger UI and OpenAPI specs are accessible

**Steps:**
1. Access Swagger UI for each service:
   - http://localhost:8081/swagger-ui.html
   - http://localhost:8082/swagger-ui.html
   - http://localhost:8083/swagger-ui.html
   - http://localhost:8084/swagger-ui.html

2. Verify OpenAPI JSON specs load:
   ```bash
   curl http://localhost:8083/v3/api-docs | jq '.paths | keys'
   curl http://localhost:8084/v3/api-docs | jq '.paths | keys'
   ```

**Expected Results (Loan Service):**
```json
[
  "/api/loans",
  "/api/loans/{id}",
  "/api/loans/{id}/accrue-interest",
  "/api/loans/{id}/mark-overdue",
  "/api/loans/{id}/repayments",
  "/api/loans/groups/{groupId}/loans"
]
```

**Expected Results (Reconciliation Service):**
```json
[
  "/api/reconciliation/sync",
  "/api/reconciliation/resolve",
  "/api/reconciliation/groups/{groupId}/variance-blocks",
  "/api/reconciliation/override/approve",
  "/api/reconciliation/groups/{groupId}/negative-pool-allowed",
  "/api/reconciliation/groups/{groupId}/status"
]
```

**Pass Criteria:** All Swagger UIs load without errors; OpenAPI specs contain expected endpoints

---

## Phase 2: Database & Persistence Verification

### Test 2.1: Schema Initialization

**Objective:** Verify all service schemas are created and tables are accessible

**Steps:**
1. Connect to PostgreSQL:
   ```bash
   psql -h localhost -U kobatrust -d kobatrust
   ```

2. Verify tables exist:
   ```sql
   \dt  -- list all tables
   \d members  -- inspect identity-group schema
   \d transactions  -- inspect ledger schema
   \d loans  -- inspect loan schema
   \d reconciliation_cycles  -- inspect reconciliation schema
   ```

3. Check migration history:
   ```sql
   SELECT version, description FROM flyway_schema_history ORDER BY version;
   ```

**Expected Results:**
```
 version |              description
---------+----------------------------------------------
       1 | init identity schema
       2 | add loan limit
       3 | add p2 1 columns
(3 rows)

 version |         description
---------+-----------------------------------
       1 | init ledger schema
(1 row)

 version |       description
---------+-----------------------------
       1 | init loan schema
(1 row)

 version |           description
---------+---------------------------------------
       1 | init reconciliation schema
(1 row)
```

**Pass Criteria:** All tables exist; Flyway migration history shows V1+ for each service

---

### Test 2.2: Connection Pool Verification

**Objective:** Verify R2DBC connection pools are initialized

**Steps:**
1. Check service metrics endpoint:
   ```bash
   curl http://localhost:8083/actuator/metrics | jq '.names | .[] | select(. | contains("db"))'
   ```

2. Inspect pool metrics:
   ```bash
   curl 'http://localhost:8083/actuator/metrics/r2dbc.pool.active' | jq .
   curl 'http://localhost:8083/actuator/metrics/r2dbc.pool.idle' | jq .
   ```

**Expected Results:**
```json
{
  "name": "r2dbc.pool.active",
  "value": 0  // or low count (connections in use)
}
{
  "name": "r2dbc.pool.idle",
  "value": 5  // configured initial-size
}
```

**Pass Criteria:** Pool metrics show active/idle connections; no connection errors in logs

---

## Phase 3: API Contract Verification

### Test 3.1: Loan Service — Create Loan

**Objective:** Verify loan creation endpoint accepts valid request and returns 201

**Request:**
```bash
curl -X POST http://localhost:8083/api/loans \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer ${TOKEN}" \
  -d '{
    "borrowerId": "550e8400-e29b-41d4-a716-446655440000",
    "groupId": "660e8400-e29b-41d4-a716-446655440000",
    "principal": "1000000",
    "interestRatePercent": "5.0",
    "cycleDays": "30",
    "disbursementDate": "2026-07-03",
    "endDate": "2026-12-03"
  }'
```

**Expected Response (HTTP 201):**
```json
{
  "id": "770e8400-e29b-41d4-a716-446655440000",
  "borrowerId": "550e8400-e29b-41d4-a716-446655440000",
  "principal": "1000000",
  "interestRatePercent": "5.0",
  "status": "ACTIVE",
  "totalInterestDue": "0",
  "totalPenaltiesDue": "0",
  "createdAt": "2026-07-03T10:00:00Z"
}
```

**Pass Criteria:** HTTP 201 returned; response contains loan ID and status "ACTIVE"

---

### Test 3.2: Loan Service — Accrue Interest

**Objective:** Verify interest accrual calculates correctly

**Setup:** Loan exists with principal 1,000,000 TZS at 5%/month

**Request:**
```bash
curl -X POST "http://localhost:8083/api/loans/770e8400-e29b-41d4-a716-446655440000/accrue-interest?cycle=1" \
  -H "Authorization: Bearer ${TOKEN}"
```

**Expected Response (HTTP 200):**
```json
{
  "id": "770e8400-e29b-41d4-a716-446655440000",
  "status": "ACTIVE",
  "totalInterestDue": "50000",  // 1,000,000 * 5%
  "totalPenaltiesDue": "0",
  "updatedAt": "2026-07-03T10:00:00Z"
}
```

**Pass Criteria:** Interest accrual calculates to 5% of principal (50,000 TZS)

---

### Test 3.3: Loan Service — Mark Overdue

**Objective:** Verify loan transitions to OVERDUE status

**Request:**
```bash
curl -X POST "http://localhost:8083/api/loans/770e8400-e29b-41d4-a716-446655440000/mark-overdue?asOf=2026-08-03" \
  -H "Authorization: Bearer ${TOKEN}"
```

**Expected Response (HTTP 200):**
```json
{
  "id": "770e8400-e29b-41d4-a716-446655440000",
  "status": "OVERDUE",
  "totalInterestDue": "50000",
  "totalPenaltiesDue": "50000",  // penalty calculated (configurable per group)
  "updatedAt": "2026-08-03T10:00:00Z",
  "daysOverdue": "31"
}
```

**Pass Criteria:** Status changes to OVERDUE; penalty calculated

---

### Test 3.4: Loan Service — Record Repayment

**Objective:** Verify repayment reduces loan due amounts

**Request:**
```bash
curl -X POST "http://localhost:8083/api/loans/770e8400-e29b-41d4-a716-446655440000/repayments" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer ${TOKEN}" \
  -d '{
    "amount": "100000",
    "description": "Monthly repayment"
  }'
```

**Expected Response (HTTP 201):**
```json
{
  "id": "880e8400-e29b-41d4-a716-446655440000",
  "loanId": "770e8400-e29b-41d4-a716-446655440000",
  "amount": "100000",
  "description": "Monthly repayment",
  "recordedAt": "2026-07-03T10:00:00Z",
  "loanRemainingDue": "900000"
}
```

**Pass Criteria:** Repayment recorded (201); loan remaining due is updated

---

### Test 3.5: Reconciliation Service — Sync External Balance

**Objective:** Verify variance is computed from book-vs-bank comparison

**Setup:** Ledger book balance = 5,000,000 TZS

**Request:**
```bash
curl -X POST "http://localhost:8084/api/reconciliation/sync?bookBalance=5000000" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer ${TOKEN}" \
  -d '{
    "groupId": "660e8400-e29b-41d4-a716-446655440000",
    "externalBalance": "4690000",  // M-Koba reported balance
    "externalSource": "M_KOBA",
    "syncedAt": "2026-07-03T09:30:00Z"
  }'
```

**Expected Response (HTTP 201):**
```json
{
  "cycleId": "990e8400-e29b-41d4-a716-446655440000",
  "groupId": "660e8400-e29b-41d4-a716-446655440000",
  "bookBalance": "5000000",
  "externalBalance": "4690000",
  "variance": "-310000",  // negative = shortfall in M-Koba
  "status": "UNRESOLVED",
  "syncedAt": "2026-07-03T09:30:00Z"
}
```

**Pass Criteria:** Variance calculated correctly (external - book); status is UNRESOLVED

---

### Test 3.6: Reconciliation Service — Check Variance Blocks

**Objective:** Verify unresolved variance blocks operations

**Setup:** Unresolved variance = -310,000 TZS (from Test 3.5)

**Request:**
```bash
curl -X GET "http://localhost:8084/api/reconciliation/groups/660e8400-e29b-41d4-a716-446655440000/variance-blocks" \
  -H "Authorization: Bearer ${TOKEN}"
```

**Expected Response (HTTP 200):**
```json
{
  "groupId": "660e8400-e29b-41d4-a716-446655440000",
  "varianceBlocks": true,
  "variance": "-310000",
  "reason": "Unresolved variance blocks all fund movements"
}
```

**Pass Criteria:** varianceBlocks is true; variance matches unresolved amount

---

### Test 3.7: Reconciliation Service — Resolve Variance

**Objective:** Verify variance can be resolved manually

**Request:**
```bash
curl -X POST "http://localhost:8084/api/reconciliation/resolve" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer ${TOKEN}" \
  -d '{
    "groupId": "660e8400-e29b-41d4-a716-446655440000",
    "resolvedAmount": "-310000",
    "correction": "Interest shortfall identified in system calculation",
    "resolvedBy": "treasurer-user",
    "resolvedAt": "2026-07-03T11:00:00Z"
  }'
```

**Expected Response (HTTP 200):**
```json
{
  "cycleId": "990e8400-e29b-41d4-a716-446655440000",
  "groupId": "660e8400-e29b-41d4-a716-446655440000",
  "status": "RESOLVED",
  "variance": "-310000",
  "resolvedAt": "2026-07-03T11:00:00Z",
  "correction": "Interest shortfall identified in system calculation"
}
```

**Pass Criteria:** Status changes to RESOLVED; subsequent variance-blocks check returns false

---

### Test 3.8: Reconciliation Service — Approve Negative Pool Override

**Objective:** Verify treasurer can approve negative pool disbursement

**Setup:** Group has no unresolved variance (from Test 3.7)

**Request:**
```bash
curl -X POST "http://localhost:8084/api/reconciliation/override/approve" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer ${TREASURER_TOKEN}" \
  -d '{
    "groupId": "660e8400-e29b-41d4-a716-446655440000",
    "memberId": "550e8400-e29b-41d4-a716-446655440000",
    "amount": "500000",
    "reason": "Emergency medical expense",
    "expiresAt": "2026-07-10T23:59:59Z",
    "approvedBy": "treasurer-user"
  }'
```

**Expected Response (HTTP 201):**
```json
{
  "id": "aaa0e8400-e29b-41d4-a716-446655440000",
  "groupId": "660e8400-e29b-41d4-a716-446655440000",
  "memberId": "550e8400-e29b-41d4-a716-446655440000",
  "amount": "500000",
  "status": "APPROVED",
  "expiresAt": "2026-07-10T23:59:59Z",
  "approvedBy": "treasurer-user",
  "approvedAt": "2026-07-03T11:30:00Z"
}
```

**Pass Criteria:** Override created (201); status is APPROVED

---

### Test 3.9: Reconciliation Service — Check Negative Pool Allowed

**Objective:** Verify approved override permits negative pool disbursement

**Setup:** Override approved in Test 3.8

**Request:**
```bash
curl -X GET "http://localhost:8084/api/reconciliation/groups/660e8400-e29b-41d4-a716-446655440000/negative-pool-allowed?memberId=550e8400-e29b-41d4-a716-446655440000&amount=500000" \
  -H "Authorization: Bearer ${TOKEN}"
```

**Expected Response (HTTP 200):**
```json
{
  "groupId": "660e8400-e29b-41d4-a716-446655440000",
  "memberId": "550e8400-e29b-41d4-a716-446655440000",
  "amount": "500000",
  "allowed": true,
  "overrideId": "aaa0e8400-e29b-41d4-a716-446655440000",
  "overrideStatus": "USED"  // marked as used after this check
}
```

**Pass Criteria:** allowed is true; override status changes to USED

---

## Phase 4: Error Handling & Guardrails

### Test 4.1: Variance Blocks Loan Accrual

**Objective:** Verify loan operations are blocked when variance is unresolved

**Setup:** Unresolved variance exists (from Test 3.5, before Test 3.7)

**Request:**
```bash
curl -X POST "http://localhost:8083/api/loans/770e8400-e29b-41d4-a716-446655440000/accrue-interest?cycle=2" \
  -H "Authorization: Bearer ${TOKEN}"
```

**Expected Response (HTTP 409 Conflict):**
```json
{
  "error": "VarianceUnresolvedException",
  "message": "Unresolved variance blocks all fund movements",
  "variance": "-310000",
  "groupId": "660e8400-e29b-41d4-a716-446655440000",
  "timestamp": "2026-07-03T10:15:00Z"
}
```

**Pass Criteria:** HTTP 409 returned; error message references unresolved variance

---

### Test 4.2: Negative Pool Without Override

**Objective:** Verify loan is rejected when negative pool is not allowed

**Setup:** No override approved; pool balance would go negative

**Request:**
```bash
curl -X POST "http://localhost:8083/api/loans" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer ${TOKEN}" \
  -d '{
    "borrowerId": "550e8400-e29b-41d4-a716-446655440000",
    "groupId": "660e8400-e29b-41d4-a716-446655440000",
    "principal": "10000000",  // exceeds available pool
    "interestRatePercent": "5.0",
    "cycleDays": "30",
    "disbursementDate": "2026-07-03",
    "endDate": "2026-12-03"
  }'
```

**Expected Response (HTTP 400 Bad Request or 409 Conflict):**
```json
{
  "error": "NegativePoolException",
  "message": "Disbursement would result in negative pool (requires override)",
  "groupId": "660e8400-e29b-41d4-a716-446655440000",
  "requestedAmount": "10000000",
  "availableBalance": "4690000",
  "shortfall": "5310000",
  "timestamp": "2026-07-03T10:30:00Z"
}
```

**Pass Criteria:** HTTP 400 or 409 returned; error explains shortfall and mentions override requirement

---

### Test 4.3: Invalid Loan Transition

**Objective:** Verify loan cannot transition to invalid state

**Setup:** Loan exists with status SETTLED

**Request:**
```bash
curl -X POST "http://localhost:8083/api/loans/999e8400-e29b-41d4-a716-446655440000/accrue-interest?cycle=3" \
  -H "Authorization: Bearer ${TOKEN}"
```

**Expected Response (HTTP 409 Conflict):**
```json
{
  "error": "InvalidLoanStateException",
  "message": "Cannot accrue interest on settled loan",
  "currentStatus": "SETTLED",
  "allowedActions": ["none"],
  "timestamp": "2026-07-03T10:45:00Z"
}
```

**Pass Criteria:** HTTP 409 returned; error explains invalid state transition

---

### Test 4.4: Override Expired

**Objective:** Verify expired override is rejected

**Setup:** Override created with expiry = 2026-07-01 (now 2026-07-03)

**Request:**
```bash
curl -X GET "http://localhost:8084/api/reconciliation/groups/660e8400-e29b-41d4-a716-446655440000/negative-pool-allowed?memberId=550e8400-e29b-41d4-a716-446655440000&amount=500000" \
  -H "Authorization: Bearer ${TOKEN}"
```

**Expected Response (HTTP 200):**
```json
{
  "groupId": "660e8400-e29b-41d4-a716-446655440000",
  "memberId": "550e8400-e29b-41d4-a716-446655440000",
  "allowed": false,
  "reason": "Override expired",
  "overrideStatus": "EXPIRED",
  "timestamp": "2026-07-03T10:50:00Z"
}
```

**Pass Criteria:** allowed is false; reason indicates expiry

---

## Phase 5: Inter-Service Communication

### Test 5.1: Loan Service Calls Reconciliation (Variance Check)

**Objective:** Verify loan service can call reconciliation service for variance validation

**Setup:** Both services running; Eureka discovery active

**Scenario:** Loan service accrues interest; internally checks variance-blocks endpoint

**Expected Behavior:**
1. Loan service receives accrue-interest request
2. Loan service calls: `GET http://reconciliation-service:8084/api/reconciliation/groups/{groupId}/variance-blocks`
3. Reconciliation service responds with varianceBlocks status
4. If varianceBlocks=true, loan service throws VarianceUnresolvedException
5. If varianceBlocks=false, loan service proceeds with accrual

**Verification (via logs):**
```
[loan-service] INFO: Checking variance status for group {groupId}
[reconciliation-service] INFO: Checking variance blocks for group {groupId}
[loan-service] INFO: Variance check passed; proceeding with interest accrual
```

**Pass Criteria:** Loan service successfully calls reconciliation service; appropriate decision made based on response

---

### Test 5.2: Loan Service Calls Reconciliation (Negative Pool Check)

**Objective:** Verify loan service can call reconciliation service for negative pool validation

**Setup:** Both services running; Eureka discovery active

**Scenario:** Loan service creates large loan; checks if negative pool is allowed

**Expected Behavior:**
1. Loan service receives create-loan request with large principal
2. Loan service calculates: pool_after_disbursement = current_pool - principal
3. If pool_after_disbursement < 0, loan service calls:
   `GET http://reconciliation-service:8084/api/reconciliation/groups/{groupId}/negative-pool-allowed?memberId={memberId}&amount={principal}`
4. Reconciliation service responds with allowed status and override details
5. If allowed=true, loan service proceeds; if allowed=false, loan service rejects

**Verification (via logs):**
```
[loan-service] WARN: Loan would exceed pool balance; checking override
[reconciliation-service] INFO: Checking negative pool override for member {memberId}
[loan-service] INFO: Override approved; proceeding with negative pool disbursement
```

**Pass Criteria:** Loan service successfully calls reconciliation service; loan creation respects override rules

---

## Phase 6: Observability & Monitoring

### Test 6.1: Structured Logging

**Objective:** Verify logs contain correlation IDs and tracing information

**Steps:**
1. Execute a complete flow (create member → create group → create loan → record transaction)
2. Extract logs from all services:
   ```bash
   docker-compose logs loan-service | grep -i correlation
   docker-compose logs ledger-service | grep -i correlation
   ```

**Expected Log Format:**
```
2026-07-03T10:00:00Z [loan-service] [req-id=550e8400-e29b-41d4-a716-446655440000] INFO: Creating loan for borrower 550e8400...
2026-07-03T10:00:05Z [ledger-service] [req-id=550e8400-e29b-41d4-a716-446655440000] INFO: Recording disbursement transaction
2026-07-03T10:00:10Z [reconciliation-service] [req-id=550e8400-e29b-41d4-a716-446655440000] INFO: Variance check: PASSED
```

**Pass Criteria:** All log entries share same correlation ID; tracing can follow request across services

---

### Test 6.2: Metrics Export

**Objective:** Verify Micrometer metrics are exported in Prometheus format

**Request:**
```bash
curl http://localhost:8083/actuator/prometheus | grep loan
```

**Expected Output (sample):**
```
# HELP jvm_memory_used_bytes The amount of used memory
# TYPE jvm_memory_used_bytes gauge
jvm_memory_used_bytes{area="heap",id="PS Eden Space",} 123456789.0
...
# HELP http_server_requests_seconds HTTP requests
# TYPE http_server_requests_seconds histogram
http_server_requests_seconds_bucket{exception="none",method="POST",status="201",uri="/api/loans",le="0.1"} 5.0
http_server_requests_seconds_bucket{exception="none",method="POST",status="201",uri="/api/loans",le="0.5"} 23.0
...
```

**Pass Criteria:** Metrics endpoint responds with Prometheus format; includes HTTP request metrics per endpoint

---

### Test 6.3: Health Endpoints

**Objective:** Verify detailed health information is available

**Request:**
```bash
curl http://localhost:8083/actuator/health | jq .
```

**Expected Response:**
```json
{
  "status": "UP",
  "components": {
    "db": {
      "status": "UP",
      "details": {
        "database": "PostgreSQL",
        "result": 1
      }
    },
    "diskSpace": {
      "status": "UP",
      "details": {
        "total": 1099511627776,
        "free": 549755813888,
        "threshold": 10485760,
        "exists": true
      }
    },
    "livenessState": {
      "status": "UP"
    },
    "readinessState": {
      "status": "UP"
    }
  }
}
```

**Pass Criteria:** All components show UP; readiness probe shows UP (ready to accept traffic)

---

## Phase 7: Data Integrity & Consistency

### Test 7.1: Transaction Ledger Consistency

**Objective:** Verify all transactions recorded in ledger match service domain events

**Steps:**
1. Create loan (disbursement transaction)
2. Accrue interest (interest transaction)
3. Record repayment (repayment transaction)
4. Query ledger: `GET /api/ledger/groups/{groupId}/transactions`
5. Verify ledger contains all 3 transactions

**Expected Ledger State:**
```json
{
  "transactions": [
    {
      "id": "xxx-001",
      "type": "DISBURSEMENT",
      "amount": "1000000",
      "memberId": "550e8400-...",
      "description": "Loan disbursement for 770e8400-...",
      "recordedAt": "2026-07-03T10:00:00Z"
    },
    {
      "id": "xxx-002",
      "type": "INTEREST",
      "amount": "50000",
      "memberId": "550e8400-...",
      "description": "Interest accrual for cycle 1",
      "recordedAt": "2026-07-03T10:05:00Z"
    },
    {
      "id": "xxx-003",
      "type": "REPAYMENT",
      "amount": "100000",
      "memberId": "550e8400-...",
      "description": "Monthly repayment",
      "recordedAt": "2026-07-03T10:10:00Z"
    }
  ],
  "runningBalance": "950000"  // 1M - 50k interest - 100k repayment
}
```

**Pass Criteria:** Ledger contains all transactions; running balance is correct

---

### Test 7.2: Loan & Ledger Synchronization

**Objective:** Verify loan due amounts match ledger entries

**Setup:** After Test 7.1

**Query Loan Service:**
```bash
curl http://localhost:8083/api/loans/770e8400-... | jq .
```

**Expected Loan State:**
```json
{
  "id": "770e8400-...",
  "principal": "1000000",
  "totalInterestDue": "50000",
  "totalPenaltiesDue": "0",
  "totalRepaid": "100000",
  "remainingDue": "950000"
}
```

**Verification:**
- Loan.totalInterestDue (50,000) matches Ledger interest entry
- Loan.totalRepaid (100,000) matches Ledger repayment entry
- Loan.remainingDue (950,000) matches Ledger running balance

**Pass Criteria:** Loan and ledger data are synchronized; no discrepancies

---

### Test 7.3: Reconciliation Cycle Consistency

**Objective:** Verify reconciliation cycle captures accurate balances

**Setup:** Multiple transactions recorded (from Tests 7.1-7.2)

**Query Reconciliation:**
```bash
curl http://localhost:8084/api/reconciliation/groups/660e8400-.../status | jq .
```

**Expected Reconciliation State:**
```json
{
  "groupId": "660e8400-...",
  "cycleId": "990e8400-...",
  "bookBalance": "5950000",  // ledger running balance
  "externalBalance": "5640000",  // M-Koba (assumed)
  "variance": "-310000",
  "status": "RESOLVED",  // resolved in Test 3.7
  "resolvedAt": "2026-07-03T11:00:00Z"
}
```

**Pass Criteria:** Book balance matches ledger; variance is recorded; status is consistent

---

## Test Execution Checklist

### Pre-Test
- [ ] Docker Compose stack started successfully
- [ ] All 7 services show UP in Eureka dashboard
- [ ] PostgreSQL schemas initialized (flyway_schema_history contains all migrations)
- [ ] Keycloak realm imported; test users created (member, treasurer, admin)

### Phase 1: Startup
- [ ] Test 1.1: All healthchecks pass
- [ ] Test 1.2: All services registered in Eureka
- [ ] Test 1.3: OpenAPI specs accessible; endpoints match expected

### Phase 2: Database
- [ ] Test 2.1: All schemas created; tables present
- [ ] Test 2.2: Connection pools initialized; metrics available

### Phase 3: API Contracts
- [ ] Test 3.1: Loan creation returns 201 + loan ID
- [ ] Test 3.2: Interest accrual calculates 5% correctly
- [ ] Test 3.3: Loan mark overdue transitions status + calculates penalty
- [ ] Test 3.4: Repayment records + reduces due amounts
- [ ] Test 3.5: Reconciliation sync computes variance
- [ ] Test 3.6: Variance blocks check returns true when unresolved
- [ ] Test 3.7: Variance resolve changes status to RESOLVED
- [ ] Test 3.8: Override approve returns 201 + APPROVED status
- [ ] Test 3.9: Negative pool check returns allowed=true + marks override USED

### Phase 4: Error Handling
- [ ] Test 4.1: Variance blocks loan accrual (HTTP 409)
- [ ] Test 4.2: Negative pool without override rejected (HTTP 400/409)
- [ ] Test 4.3: Invalid loan state transition rejected (HTTP 409)
- [ ] Test 4.4: Expired override rejected (allowed=false)

### Phase 5: Inter-Service
- [ ] Test 5.1: Loan service calls reconciliation for variance; respects response
- [ ] Test 5.2: Loan service calls reconciliation for negative pool; respects override

### Phase 6: Observability
- [ ] Test 6.1: Logs contain correlation IDs; tracing works across services
- [ ] Test 6.2: Prometheus metrics export successful; HTTP metrics present
- [ ] Test 6.3: Health endpoints show all components UP; readiness UP

### Phase 7: Consistency
- [ ] Test 7.1: Ledger contains all transactions; balances consistent
- [ ] Test 7.2: Loan due amounts match ledger entries
- [ ] Test 7.3: Reconciliation cycle book/external balances correct

---

## Success Criteria (Overall)

✅ **PASS** if:
- All 29 tests pass
- No critical errors in service logs
- Correlation IDs present in all logs
- Eureka dashboard shows all 7 services UP
- OpenAPI endpoints match specification
- Domain model invariants enforced (variance blocks, negative pool)
- Data consistency verified across services

❌ **FAIL** if:
- Any service fails healthcheck
- OpenAPI endpoints missing or misconfigured
- Variance blocks not enforced
- Negative pool override logic broken
- Ledger/loan/reconciliation data inconsistency
- Critical errors in logs (NullPointerException, IOException, etc.)

---

## Regression Prevention

### Automated Test Suite (for CI/CD)

```bash
#!/bin/bash
# e2e-test.sh — automated E2E validation

set -e

# Health checks
echo "Testing healthchecks..."
for port in 8081 8082 8083 8084; do
  curl -f http://localhost:$port/actuator/health/readiness || exit 1
done

# Loan operations
echo "Testing loan operations..."
LOAN_ID=$(curl -s -X POST http://localhost:8083/api/loans \
  -H "Content-Type: application/json" \
  -d '...' | jq -r '.id')

curl -f http://localhost:8083/api/loans/$LOAN_ID || exit 1

# Reconciliation guardrails
echo "Testing reconciliation guardrails..."
VARIANCE_BLOCKS=$(curl -s http://localhost:8084/api/reconciliation/groups/.../ \
  -H "..." | jq '.varianceBlocks')
[ "$VARIANCE_BLOCKS" = "true" ] || exit 1

echo "All tests passed!"
```

### Monitoring Dashboard (Grafana)

- Track: Service uptime, request latency, error rates
- Alerts: If variance unresolved > 24 hours, or negative pool override used
- Dashboards: Per-service health, loan funnel, reconciliation status

---

## Conclusion

This E2E test plan validates Phase 2 services are production-ready. All tests should pass before Phase 3 (Analytics Service) approval.

**Next Steps:**
1. Set up test environment with Docker Compose
2. Execute test phases in order (1→7)
3. Document any failures and remediate
4. Archive test results for audit trail
5. Schedule Phase 3 kickoff upon completion

