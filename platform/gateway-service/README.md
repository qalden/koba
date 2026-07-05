# Gateway Service (Backend-for-Frontend)

**Purpose:** Single entry point, OAuth2 relay, BFF routing profiles, and reconciliation workflow orchestration.

**Phase:** Phase 4 (Web Pilot) - Active

---

## Architecture

### BFF Pattern

Acts as **Backend-for-Frontend** adapter:
1. **Web Profile** (`/api/reconcile`, `/api/analytics`, etc.) - React SPA client
2. **Mobile Profile** (future) - React Native client

Each profile provides **client-tailored payloads** without duplication of domain logic.

### Layering

```
bff/reconciliation/
  ├── ReconciliationBffController        REST endpoints
  ├── dto/request/                       Upload, Export requests
  ├── dto/response/                      Status, Audit, Export responses
  └── service/
      ├── ReconciliationBffService       Interface (orchestration contract)
      └── ReconciliationBffServiceImpl    Implementation (reactive)

bff/analytics/
  └── [Similar structure for analytics]

config/
  ├── WebClientConfig                    Reactive HTTP client
  ├── SecurityConfig                     OAuth2 resource server
  └── CorsConfig                         CORS policy

routes/ (application.yml)
  ├── identity-group-service routing
  ├── ledger-service routing
  ├── loan-service routing
  ├── reconciliation-service routing
  ├── analytics-service routing
  └── notification-service routing
```

---

## BFF Endpoints

### Reconciliation Upload & Workflow

```
POST   /api/reconcile/upload
       Upload Excel file, initiate parsing
       Payload: multipart/form-data
       Response: ReconciliationUploadResponse {reconciliationId, status}
       Status:   201 CREATED

GET    /api/reconcile/{reconciliationId}/status
       Get real-time reconciliation progress
       Response: ReconciliationStatusResponse {status, progress, matchedCount, variance}
       Status:   200 OK

POST   /api/reconcile/{reconciliationId}/resolve
       Resolve variance (matched transactions applied)
       Response: 200 OK
       Status:   200 OK

GET    /api/reconcile/{reconciliationId}/audit
       Retrieve audit trail for reconciliation
       Response: ReconciliationAuditResponse {entries}
       Status:   200 OK
```

### Export Data

```
POST   /api/reconcile/export
       Export reconciliation data in requested format
       Body:     ExportRequest {format, includeUnmatched, includeAuditTrail}
       Response: File download (CSV/XLSX/PDF)
       Status:   200 OK

GET    /api/reconcile/{reconciliationId}/export
       Export with query parameters
       Params:   format=CSV|XLSX|PDF, includeUnmatched=true|false, includeAuditTrail=true|false
       Response: File download
       Status:   200 OK
```

### Route Pass-Through

```
/api/members/**         → identity-group-service:8083
/api/groups/**          → identity-group-service:8083
/api/transactions/**    → ledger-service:8084
/api/loans/**           → loan-service:8086
```

---

## Services

### ReconciliationBffService

Orchestrates the Excel reconciliation workflow:

```java
// Upload and parse Excel
uploadAndParseExcel(FilePart file, UUID groupId)
  → Returns reconciliationId + status
  
// Track progress
getReconciliationStatus(UUID reconciliationId)
  → Returns progress %, matched count, variance
  
// Resolve workflow
resolveReconciliation(UUID reconciliationId)
  → Applies matched transactions
  
// Audit trail
getAuditTrail(UUID reconciliationId)
  → Returns timestamped action log
```

### ExportService

Generates reconciliation reports:

```java
// Multiple formats
exportAsCsv(reconciliationId, includeUnmatched, includeAuditTrail)
  → Resource (CSV file bytes)
  
exportAsExcel(reconciliationId, ...)
  → Resource (XLSX file bytes)
  
exportAsPdf(reconciliationId, ...)
  → Resource (PDF file bytes)
  
// Format-agnostic dispatcher
export(ExportRequest)
  → Routes to appropriate exporter
```

---

## Configuration

### Route Aggregation (application.yml)

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: reconciliation-service
          uri: lb://reconciliation-service
          predicates:
            - Path=/api/reconciliation/**,/api/variance/**
          filters:
            - StripPrefix=1
            - AuthFilter
```

### Resilience

- **Circuit Breaker** on slow services
- **Retry** on transient failures
- **Timeout** per route (5s default)

### Security

```yaml
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: http://keycloak:8080/realms/kobatrust
          jwk-set-uri: http://keycloak:8080/realms/kobatrust/protocol/openid-connect/certs
```

---

## Testing

### Controller Tests

```
ReconciliationBffControllerTest
  - Upload endpoint contract
  - Status endpoint contract
  - Resolve endpoint contract
  - Audit endpoint contract
```

### Integration Tests

```
ReconciliationBffIntegrationTest (10 tests)
  - Export as CSV
  - Export as XLSX
  - Export as PDF
  - Query parameter exports
  - Content-Disposition headers
  - MIME type verification
  - File name format
  - All option combinations
```

### Export Service Tests

```
ExportServiceTest (14 tests)
  - CSV generation with/without options
  - Excel generation with/without options
  - PDF generation with/without options
  - Format enum validation
  - MIME type verification
  - File extension verification
```

### Run Tests

```bash
mvn -pl :gateway-service test
mvn -pl :gateway-service test -Dtest=*IntegrationTest
mvn -pl :gateway-service test -Dtest=ExportServiceTest
```

---

## Deployment

### Docker

```bash
docker build -f platform/gateway-service/Dockerfile -t gateway-service:1.0 .
docker-compose -f deploy/docker-compose.yml up gateway-service
```

### Health Check

```
GET http://localhost:8080/actuator/health
GET http://localhost:8080/actuator/prometheus
```

### Routing Verification

```bash
# Check routes are registered
curl http://localhost:8080/actuator/gateway/routes

# Test route to reconciliation-service
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/reconciliation/groups/{groupId}/status
```

---

## Observability

### Logs

```
[gateway-service] Route to identity-group-service: /api/members/123
[gateway-service] Export initiated: reconciliation-{id}.csv
[gateway-service] Circuit breaker OPEN on reconciliation-service (timeout)
```

### Metrics

```
gateway_requests_total{route="identity-group-service"}
gateway_requests_duration_seconds{route="identity-group-service"}
gateway_circuit_breaker_status{route="reconciliation-service"}
```

### Tracing

Correlation IDs propagated:
```
X-Trace-Id: 4ba3f1d1a6c55a71
X-Span-Id: e60e8ac7d51f319f
```

---

## Client Integration

### React SPA Upload Flow

```typescript
// Upload Excel
const response = await fetch('/api/reconcile/upload', {
  method: 'POST',
  headers: { 'Authorization': `Bearer ${token}` },
  body: formData  // FormData with File
});
const { reconciliationId, status } = await response.json();

// Poll status
const statusResponse = await fetch(
  `/api/reconcile/${reconciliationId}/status`,
  { headers: { 'Authorization': `Bearer ${token}` } }
);
const { progress, matchedCount, variance } = await statusResponse.json();

// Resolve
await fetch(`/api/reconcile/${reconciliationId}/resolve`, {
  method: 'POST',
  headers: { 'Authorization': `Bearer ${token}` }
});

// Export
window.location.href = `/api/reconcile/export?format=CSV&reconciliationId=${reconciliationId}`;
```

---

## Troubleshooting

| Issue | Diagnosis | Solution |
|-------|-----------|----------|
| 502 Bad Gateway | Service unavailable | Check service health: `curl localhost:8085/actuator/health` |
| 401 Unauthorized | Token missing/expired | Refresh token or login again |
| 403 Forbidden | Insufficient role | Check user role in Keycloak: TREASURER/ADMIN required |
| Slow export | Large reconciliation | Export runs synchronously; consider async in future |
| File download fails | Content-Disposition missing | Verify export endpoint returns proper headers |

---

## Related Documentation

- **Architecture:** `/docs/c4-diagrams/c4-model.md`
- **API Contracts:** OpenAPI at endpoints (e.g., `:8080/swagger-ui.html` via Springdoc)
- **Reconciliation Service:** `/services/reconciliation-service/README.md`
- **ADRs:** `/docs/adrs/ADR-002-service-boundaries.md`

---

## Support & Escalation

- **Issues:** "Gateway Service" label
- **On-call:** PagerDuty
- **Security:** security@kobatrust.local
