# E2E Test Plan — Phase 3 (Analytics Service)

**Date:** 2026-07-03  
**Scope:** End-to-end integration testing for the 5 analytics endpoints  
**Services Tested:** identity-group, ledger, loan, reconciliation, analytics  
**Infrastructure:** Docker Compose stack (11 services)

---

## Test Environment Setup

### Prerequisites

1. **Docker & Docker Compose:** Installed and running
2. **Keycloak:** Running with `kobatrust` realm and test user configured
3. **All 5 microservices:** Healthy and registered with Eureka
4. **Test data:** Populated in ledger/loan services (see "Test Data Setup" below)

### Stack Startup

```bash
cd /Users/denniskalula/Dropbox/My\ Source/source/repos/koba/deploy
export DATABASE_PASSWORD=dev_password_123
docker-compose up -d

# Wait 60-90 seconds for services to become healthy
sleep 90

# Verify all services are UP
docker-compose ps
```

### Expected Output
```
NAME                   STATUS              PORTS
postgres               Up (healthy)        5432
zookeeper              Up (healthy)        2181
kafka                  Up (healthy)        9092
keycloak               Up (healthy)        8080
config-service         Up (healthy)        8888
discovery-service      Up (healthy)        8761
gateway-service        Up (healthy)        8080
identity-group-service Up (healthy)        8081
ledger-service         Up (healthy)        8082
loan-service           Up (healthy)        8083
reconciliation-service Up (healthy)        8084
analytics-service      Up (healthy)        8085
```

---

## Test Data Setup

Before running E2E tests, populate the stack with sample data:

### 1. Create Test Group & Members

**Endpoint:** `POST /api/identity-groups`

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/realms/kobatrust/protocol/openid-connect/token \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=web&username=treasurer&password=treasurer123&grant_type=password" \
  | jq -r '.access_token')

GROUP_ID=$(curl -s -X POST http://localhost:8081/api/identity-groups \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "groupName": "Test WANA Trust Fund",
    "description": "E2E test group",
    "cycleLength": 30,
    "interestRate": 5.0
  }' | jq -r '.groupId')

echo "Created group: $GROUP_ID"
```

### 2. Add Members to Group

**Endpoint:** `POST /api/groups/{groupId}/members`

```bash
for i in {1..12}; do
  curl -s -X POST http://localhost:8081/api/groups/$GROUP_ID/members \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    -d "{
      \"memberId\": \"member-$i\",
      \"memberName\": \"Member $i\",
      \"email\": \"member$i@example.com\",
      \"role\": \"MEMBER\"
    }"
done
```

### 3. Record Member Contributions

**Endpoint:** `POST /api/ledger/transactions`

```bash
for i in {1..12}; do
  curl -s -X POST http://localhost:8082/api/ledger/transactions \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    -d "{
      \"groupId\": \"$GROUP_ID\",
      \"memberId\": \"member-$i\",
      \"type\": \"CONTRIBUTION\",
      \"amount\": 500000,
      \"description\": \"Monthly contribution\"
    }"
done
```

### 4. Create Test Loans

**Endpoint:** `POST /api/loans`

```bash
for i in {1..10}; do
  curl -s -X POST http://localhost:8083/api/loans \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    -d "{
      \"groupId\": \"$GROUP_ID\",
      \"borrowerId\": \"member-$i\",
      \"principal\": 1000000,
      \"interestRate\": 5.0,
      \"cycleDays\": 30,
      \"status\": \"ACTIVE\"
    }"
done
```

### 5. Record Repayments

**Endpoint:** `POST /api/loans/{loanId}/repay`

```bash
# Get loans
LOANS=$(curl -s -H "Authorization: Bearer $TOKEN" \
  http://localhost:8083/api/loans?groupId=$GROUP_ID | jq -r '.[].loanId')

for LOAN_ID in $LOANS; do
  curl -s -X POST http://localhost:8083/api/loans/$LOAN_ID/repay \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    -d "{
      \"memberId\": \"member-1\",
      \"amount\": 500000,
      \"date\": \"2026-06-20\"
    }"
done
```

### 6. Record Reconciliation

**Endpoint:** `POST /api/reconciliation/variance`

```bash
curl -s -X POST http://localhost:8084/api/reconciliation/variance \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"groupId\": \"$GROUP_ID\",
    \"recordedBalance\": 4500000,
    \"actualBalance\": 4500000,
    \"varianceReason\": \"Monthly reconciliation\"
  }"
```

---

## Test Scenarios

### Scenario 1: Fund Funnel Analytics

**Objective:** Verify funnel aggregation across loan lifecycle states

**Test ID:** `E2E-P3-001`

**Endpoint:** `GET /api/analytics/groups/{groupId}/funnel`

**Preconditions:**
- Test group created with 10 loans
- Loans in various states: 7 ACTIVE, 2 OVERDUE, 1 SETTLED
- All loans have disbursements recorded

**Steps:**

1. Acquire OAuth2 token (see "Test Data Setup")
2. Call funnel endpoint
3. Validate response structure and counts

**Request:**
```bash
curl -s -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8085/api/analytics/groups/$GROUP_ID/funnel" | jq .
```

**Expected Response:**
```json
{
  "requestedCount": 10,
  "requestedAmount": 10000000,
  "approvedCount": 10,
  "approvedAmount": 10000000,
  "disbursedCount": 10,
  "disbursedAmount": 10000000,
  "pendingApprovalCount": 0,
  "pendingApprovalAmount": 0,
  "declinedCount": 0,
  "declinedAmount": 0
}
```

**Assertions:**
- [ ] HTTP 200 OK
- [ ] `requestedCount` == 10
- [ ] `approvedAmount` == `disbursedAmount` (all approved loans disbursed)
- [ ] `pendingApprovalCount` == 0 (all approved)
- [ ] Response time < 2s

**Negative Test:** Invalid group ID
```bash
curl -s -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8085/api/analytics/groups/invalid-uuid/funnel" | jq .
```

**Expected:** HTTP 404 `{"error": "Group not found"}`

---

### Scenario 2: Arrears Analysis

**Objective:** Identify overdue loans and age them correctly

**Test ID:** `E2E-P3-002`

**Endpoint:** `GET /api/analytics/groups/{groupId}/arrears`

**Preconditions:**
- 3 loans are overdue (end date > 30 days ago)
- 2 loans are 45+ days overdue
- 1 loan is 90+ days overdue
- All loans have associated borrowers with recorded repayments

**Steps:**

1. Query arrears endpoint
2. Validate overdue count and age buckets
3. Verify member-level aggregation

**Request:**
```bash
curl -s -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8085/api/analytics/groups/$GROUP_ID/arrears" | jq .
```

**Expected Response:**
```json
{
  "totalOverdueLoans": 3,
  "totalOverdueAmount": 3000000,
  "memberArrears": [
    {
      "memberId": "member-1",
      "memberName": "Member 1",
      "overdueLoansCount": 1,
      "overdueAmount": 1000000,
      "daysOverdue": 92,
      "lastActivityDate": "2026-04-30"
    },
    {
      "memberId": "member-2",
      "memberName": "Member 2",
      "overdueLoansCount": 1,
      "overdueAmount": 1000000,
      "daysOverdue": 47,
      "lastActivityDate": "2026-05-16"
    },
    {
      "memberId": "member-3",
      "memberName": "Member 3",
      "overdueLoansCount": 1,
      "overdueAmount": 1000000,
      "daysOverdue": 35,
      "lastActivityDate": "2026-05-28"
    }
  ],
  "averageDaysOverdue": 58,
  "oldest30Days": 1,
  "oldest60Days": 1,
  "oldest90Days": 1
}
```

**Assertions:**
- [ ] HTTP 200 OK
- [ ] `totalOverdueLoans` == 3
- [ ] `oldest30Days` + `oldest60Days` + `oldest90Days` == 3
- [ ] All `memberArrears[*].daysOverdue` > 0
- [ ] Member names resolved (from identity-group-service)

**Error Test:** Unresolved variance
```bash
# Simulate unresolved variance; call should fail
curl -s -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8085/api/analytics/groups/$GROUP_ID/arrears?strict=true"
```

**Expected:** HTTP 409 (if variance unresolved and strict mode enabled)

---

### Scenario 3: Member Attribution

**Objective:** Verify full financial attribution per member

**Test ID:** `E2E-P3-003`

**Endpoint:** `GET /api/analytics/groups/{groupId}/attribution`

**Preconditions:**
- 12 members in group
- Each contributed 500k (total 6M)
- 10 loans disbursed (total 10M, at 5%/month interest)
- Various repayments recorded
- 1 penalty assessed on member-5

**Steps:**

1. Call attribution endpoint
2. Validate per-member balances
3. Verify sum of all balances

**Request:**
```bash
curl -s -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8085/api/analytics/groups/$GROUP_ID/attribution" | jq .
```

**Expected Response (sample member):**
```json
{
  "groupId": "$GROUP_ID",
  "groupName": "Test WANA Trust Fund",
  "memberAttributions": [
    {
      "memberId": "member-1",
      "memberName": "Member 1",
      "totalContributed": 500000,
      "totalBorrowed": 1000000,
      "totalRepaid": 500000,
      "interestEarned": 50000,
      "penaltiesPaid": 0,
      "currentBalance": 50000,
      "balanceDirection": "POSITIVE"
    },
    {
      "memberId": "member-5",
      "memberName": "Member 5",
      "totalContributed": 500000,
      "totalBorrowed": 1000000,
      "totalRepaid": 500000,
      "interestEarned": 50000,
      "penaltiesPaid": 10000,
      "currentBalance": 40000,
      "balanceDirection": "POSITIVE"
    }
  ]
}
```

**Assertions:**
- [ ] HTTP 200 OK
- [ ] `memberAttributions.length` == 12
- [ ] Sum of all `currentBalance` matches pool balance (within rounding)
- [ ] Members with penalties have `penaltiesPaid` > 0
- [ ] All members accounted for

---

### Scenario 4: Share-Out Projection

**Objective:** Calculate projected dividend per member

**Test ID:** `E2E-P3-004`

**Endpoint:** `GET /api/analytics/groups/{groupId}/projection`

**Preconditions:**
- Pool balance is 2.5M (6M contributions − 3.5M outstanding loans)
- All 12 members active
- No negative balances

**Steps:**

1. Query projection endpoint
2. Validate per-member share amount
3. Verify total equals pool balance

**Request:**
```bash
curl -s -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8085/api/analytics/groups/$GROUP_ID/projection" | jq .
```

**Expected Response:**
```json
{
  "groupId": "$GROUP_ID",
  "poolBalance": 2500000,
  "memberCount": 12,
  "sharePerMember": 208333.33,
  "totalProjectedShareOut": 2500000,
  "projectionDate": "2026-07-03",
  "notes": "Based on current pool balance and member count"
}
```

**Assertions:**
- [ ] HTTP 200 OK
- [ ] `poolBalance` matches ledger running balance
- [ ] `totalProjectedShareOut` == `poolBalance`
- [ ] `sharePerMember` == `poolBalance / memberCount`
- [ ] Response time < 1s

**Edge Case Test:** Negative pool (should block or warn)
```bash
# If pool becomes negative, projection should return error
# This depends on reconciliation guardrails
```

---

### Scenario 5: Export Analytics to Excel

**Objective:** Verify multi-sheet XLSX export with all analytics

**Test ID:** `E2E-P3-005`

**Endpoint:** `POST /api/analytics/export`

**Preconditions:**
- All 4 analytics computations above have completed
- Test data is stable
- Only ADMIN / TREASURER role can export

**Steps:**

1. Call export endpoint with request body
2. Validate file is returned (binary XLSX)
3. Unzip XLSX and validate sheet structure
4. Verify each sheet contains expected data

**Request:**
```bash
curl -s -X POST \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "groupId": "'$GROUP_ID'",
    "includeAttribution": true,
    "includeProjection": true
  }' \
  "http://localhost:8085/api/analytics/export" \
  -o /tmp/analytics.xlsx

# Verify file size
ls -lh /tmp/analytics.xlsx
```

**Expected:**
- HTTP 200 OK
- Content-Type: `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`
- File size > 50 KB (with data)
- Filename format: `analytics_<groupId>_<timestamp>.xlsx`

**Sheet Structure (unzip and verify):**

```bash
unzip -l /tmp/analytics.xlsx | grep "xl/worksheets/"
```

**Expected Sheets:**
- `sheet1.xml` → Funnel (counts/amounts by status)
- `sheet2.xml` → Arrears (overdue loans, age buckets)
- `sheet3.xml` → Attribution (member balances)
- `sheet4.xml` → Projection (share-out per member)
- `sheet5.xml` → Summary (group metadata, dates)

**Assertions:**
- [ ] HTTP 200 OK
- [ ] File is valid XLSX (unzip succeeds)
- [ ] 5 sheets present with correct names
- [ ] Funnel sheet has header row + 1 data row
- [ ] Arrears sheet has header row + N data rows (one per overdue member)
- [ ] Attribution sheet has header row + 12 data rows (one per member)
- [ ] Projection sheet has header row + summary
- [ ] All numeric cells formatted as numbers (not text)
- [ ] Currency column formatted with TZS symbol

**Error Test:** Unauthorized role (MEMBER attempting export)
```bash
# Use MEMBER token instead of TREASURER
curl -s -X POST \
  -H "Authorization: Bearer $MEMBER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"groupId": "'$GROUP_ID'"}' \
  "http://localhost:8085/api/analytics/export"
```

**Expected:** HTTP 403 Forbidden

---

## Inter-Service Communication Tests

### Test 5a: Ledger Service Adapter

**Objective:** Verify analytics can fetch ledger data

**Test ID:** `E2E-P3-005a`

**Steps:**

1. Analytics calls ledger-service via OpenFeign to fetch running balance
2. Verify call succeeds (no 404/502)
3. Check response time < 2s

**Validation:**
```bash
# Check analytics logs for adapter calls
docker-compose logs analytics-service | grep "LedgerServiceAdapter"
```

**Expected:** Log line with timestamp and call duration
```
2026-07-03 13:58:40 [http-nio-8085-exec-1] AnalyticsController - Fetching ledger balance for group <uuid>
2026-07-03 13:58:41 [http-nio-8085-exec-1] LedgerServiceAdapter - Called ledger-service [200 OK in 850ms]
```

### Test 5b: Loan Service Adapter

**Objective:** Verify analytics can fetch loan data (by status, overdue calculation)

**Test ID:** `E2E-P3-005b`

**Steps:**

1. Analytics calls loan-service for loans by status (OVERDUE)
2. Verify filtering is correct
3. Check if overdue calculation matches loan-service logic

**Validation:**
```bash
docker-compose logs loan-service | grep -i "overdue"
```

### Test 5c: Identity Service Adapter

**Objective:** Verify member name resolution

**Test ID:** `E2E-P3-005c`

**Steps:**

1. Analytics fetches member details from identity-group-service
2. Verify all member names are resolved in attribution response
3. No null/missing names in output

**Assertion:** All `memberArrears[*].memberName` fields are non-empty

### Test 5d: Reconciliation Service Adapter

**Objective:** Verify analytics respects variance guard

**Test ID:** `E2E-P3-005d`

**Preconditions:** Unresolved variance in system

**Steps:**

1. Set variance to non-zero in reconciliation-service
2. Attempt to export analytics
3. Verify export is blocked or warned

**Expected:** Export returns error or warning
```json
{
  "error": "Cannot export while variance is unresolved",
  "variance": -310000
}
```

---

## Non-Functional Tests

### Performance Test

**Test ID:** `E2E-P3-NF-001`

**Objective:** All endpoints respond within SLA

**Target SLAs:**
- Funnel endpoint: < 2s
- Arrears endpoint: < 3s (more complex aggregation)
- Attribution endpoint: < 3s
- Projection endpoint: < 1s
- Export endpoint: < 10s

**Test:**
```bash
for endpoint in funnel arrears attribution projection; do
  echo "Testing $endpoint..."
  time curl -s -H "Authorization: Bearer $TOKEN" \
    "http://localhost:8085/api/analytics/groups/$GROUP_ID/$endpoint" > /dev/null
done
```

**Pass Criteria:** All endpoints < target SLA

### Concurrency Test

**Test ID:** `E2E-P3-NF-002`

**Objective:** Analytics handles multiple concurrent requests

**Test:** 10 concurrent requests to each endpoint
```bash
for i in {1..10}; do
  curl -s -H "Authorization: Bearer $TOKEN" \
    "http://localhost:8085/api/analytics/groups/$GROUP_ID/funnel" &
done
wait
```

**Pass Criteria:** All requests return 200 OK (no 503 Service Unavailable)

### Error Handling Test

**Test ID:** `E2E-P3-NF-003`

**Objective:** Analytics gracefully handles missing services

**Test:** Stop one upstream service (e.g., ledger-service) and retry analytics calls

```bash
docker-compose stop ledger-service
sleep 5

# Attempt analytics calls
curl -s -H "Authorization: Bearer $TOKEN" \
  "http://localhost:8085/api/analytics/groups/$GROUP_ID/funnel"

docker-compose start ledger-service
```

**Expected:** Graceful degradation; partial data returned or clear error message

---

## Security Tests

### Test 6a: Authentication Required

**Test ID:** `E2E-P3-SEC-001`

**Objective:** Unauthenticated requests are rejected

**Test:**
```bash
curl -s "http://localhost:8085/api/analytics/groups/$GROUP_ID/funnel"
```

**Expected:** HTTP 401 Unauthorized

### Test 6b: Authorization by Role

**Test ID:** `E2E-P3-SEC-002`

**Objective:** Only authorized roles can export

**Test:**
```bash
# MEMBER token (read-only)
curl -s -X GET \
  -H "Authorization: Bearer $MEMBER_TOKEN" \
  "http://localhost:8085/api/analytics/groups/$GROUP_ID/funnel"
# Expected: 200 OK (read allowed)

# Try export with MEMBER token
curl -s -X POST \
  -H "Authorization: Bearer $MEMBER_TOKEN" \
  "http://localhost:8085/api/analytics/export"
# Expected: 403 Forbidden (write requires TREASURER)
```

### Test 6c: Token Expiration

**Test ID:** `E2E-P3-SEC-003`

**Objective:** Expired tokens are rejected

**Test:**
```bash
# Use old/expired token
EXPIRED_TOKEN="eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."

curl -s -H "Authorization: Bearer $EXPIRED_TOKEN" \
  "http://localhost:8085/api/analytics/groups/$GROUP_ID/funnel"
```

**Expected:** HTTP 401 Unauthorized

---

## Test Execution Checklist

- [ ] **Setup:** Docker stack running, services healthy
- [ ] **Data:** Test group, members, loans, contributions, repayments created
- [ ] **Scenario 1:** Funnel analytics returns correct counts
- [ ] **Scenario 2:** Arrears correctly identifies overdue loans
- [ ] **Scenario 3:** Attribution per member is accurate
- [ ] **Scenario 4:** Projection calculates share-out
- [ ] **Scenario 5:** Export generates valid XLSX file
- [ ] **5a-5d:** Inter-service calls succeed
- [ ] **NF-001:** All endpoints meet SLA
- [ ] **NF-002:** Concurrency test passes
- [ ] **NF-003:** Error handling graceful
- [ ] **SEC-001:** Auth required
- [ ] **SEC-002:** Authorization enforced
- [ ] **SEC-003:** Token expiration rejected

---

## Test Execution Report Template

```markdown
## Phase 3 E2E Test Execution Report

**Date:** [DATE]  
**Tester:** [NAME]  
**Environment:** Docker Compose (local dev)  
**Duration:** [TIME]

### Results Summary
- **Total Scenarios:** 5 + 7 supporting
- **Passed:** ✅ XX/XX
- **Failed:** ❌ 0/XX
- **Skipped:** ⊘ 0/XX

### Scenario Results
| ID | Scenario | Result | Notes |
|----|----------|--------|-------|
| E2E-P3-001 | Funnel Analytics | ✅ PASS | Response time 850ms |
| E2E-P3-002 | Arrears Analysis | ✅ PASS | All age buckets correct |
| E2E-P3-003 | Attribution | ✅ PASS | Member balances verified |
| E2E-P3-004 | Projection | ✅ PASS | Share-out calculated |
| E2E-P3-005 | Export | ✅ PASS | XLSX valid, 5 sheets |

### Known Issues
- None

### Recommendations
- Ready for Phase 4 development
- No blockers identified

### Sign-Off
- Tester: ________________________
- Date: ________________________
```

---

## Cleanup After Testing

```bash
# Stop the Docker stack
cd /Users/denniskalula/Dropbox/My\ Source/source/repos/koba/deploy
docker-compose down

# Optional: Remove volumes to reset database
docker-compose down -v

# Verify cleanup
docker-compose ps  # Should show no containers
```

---

## References

- **Analytics Service:** `/Users/denniskalula/Dropbox/My Source/source/repos/koba/services/analytics-service/`
- **Docker Compose:** `/Users/denniskalula/Dropbox/My Source/source/repos/koba/deploy/docker-compose.yml`
- **Keycloak Config:** `/Users/denniskalula/Dropbox/My Source/source/repos/koba/deploy/keycloak/`
- **OpenAPI Spec:** `/services/analytics-service/src/main/resources/openapi.yml`

---

**E2E testing validates Phase 3 completion. All scenarios must pass before Phase 4 or release.**
