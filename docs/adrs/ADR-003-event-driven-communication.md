# ADR-003: Event-Driven Communication (Tier 1 → Tier 2)

**Date:** 2026-06-29  
**Status:** Accepted  
**Context:** KobaTrust has Tier 1 (writes) and Tier 2 (reads). Tier 1 must not wait for Tier 2.

**Decision:** Use event streaming (Kafka) for Tier 1 → Tier 2 communication. Tier 1 services emit domain events after state change; Tier 2 services consume asynchronously.

## Event Topics

| Topic | Emitted By | Consumed By | Event Schema |
|-------|-----------|-------------|--------------|
| `ledger.transaction.posted` | ledger-service | analytics-service, notification-service | `{ transactionId, groupId, memberId, amount, type, postedAt }` |
| `loan.status.changed` | loan-service | analytics-service, notification-service | `{ loanId, groupId, borrowerId, oldStatus, newStatus, effectiveDate }` |
| `loan.interest.accrued` | loan-service | ledger-service | `{ loanId, borrowerId, cycleStart, cycleEnd, interestAmount }` |
| `loan.penalty.accrued` | loan-service | ledger-service | `{ loanId, borrowerId, penaltyAmount }` |
| `reconciliation.resolved` | reconciliation-service | analytics-service, notification-service | `{ cycleId, groupId, variance, status, resolvedAt }` |

## Event Publishing Flow

```
Tier 1 Write (ledger-service)
  ↓
Domain Logic (Loan.accrueInterest())
  ↓
Emit Event (loan.interest.accrued)
  ↓
Save to Database (Repository.save())
  ↓
Publish to Kafka
  ↓
Tier 2 Consumer (analytics-service)
  ↓
Update Denormalized View
```

## Event Resilience

- **At-least-once delivery:** Kafka default; Tier 2 must be idempotent
- **Dead-letter topic:** Failed events → `dlq.{topic}` for manual intervention
- **Event versioning:** Events include `version` field; Tier 2 handles old versions gracefully

---

## Rationale

**Why Kafka over RabbitMQ?**
- Replay capability (rebuild Tier 2 from history)
- Log-like semantics (append-only)
- Better for multi-consumer scenarios

**Why events over service calls?**
- Tier 1 doesn't wait for Tier 2 (high availability)
- Loose coupling (Tier 2 can be offline)
- Natural audit trail (event log)

---

## Trade-offs

| Aspect | Benefit | Cost |
|--------|---------|------|
| Async communication | Fast writes, decoupling | Eventual consistency (lag in reads) |
| Event versioning | Forward compatibility | Complex versioning logic |
| Replay capability | Rebuild without code change | Requires idempotent handlers |

---

## References

- Kafka broker in docker-compose.yml (topic provisioning in deploy/elk/logstash.conf)
