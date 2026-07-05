# ADR-004: Reconciliation State Machine Pattern

**Status:** ACCEPTED (2026-07-05)

**Context:**

The reconciliation workflow for Excel-based book-vs-bank variance resolution requires strict phase progression:
1. **PARSING** - Excel file uploaded and transaction data extracted
2. **MATCHING** - Parsed transactions matched against system ledger
3. **VARIANCE_RESOLUTION** - Unmatched items reviewed, variance calculated
4. **AUDIT_LOG** - Resolution finalized, audit trail recorded
5. **RESOLVED** or **APPROVED_WITH_OVERRIDE** - Terminal states

Without explicit state machine enforcement, the workflow risks:
- Out-of-order phase execution (e.g., skipping matching to audit)
- Invalid state transitions after completion
- Loss of audit context
- Inconsistent progress tracking

**Decision:**

Implement a **state machine pattern** with:
1. **ReconciliationStatus enum** - Defines valid states + terminal detection
2. **ReconciliationStateMachine utility** - Enforces transitions, prevents invalid ops
3. **ReconciliationCycle aggregate** - Integrates state machine, emits domain events
4. **Progress percentage mapping** - PARSING=20%, MATCHING=40%, ..., RESOLVED=100%

**Key Rules:**

- Forward-only progression (no reverting to earlier phases)
- Terminal states (RESOLVED, APPROVED_WITH_OVERRIDE, FAILED) cannot transition
- FAILED reachable from any non-terminal state (allows recovery workflow)
- State transitions emit domain events for audit trail
- Cannot skip phases (PARSING → MATCHING only, not PARSING → AUDIT_LOG)

**Benefits:**

1. **Type Safety** - Compiler enforces valid state transitions
2. **Audit Trail** - Each transition generates domain event (who, what, when)
3. **Progress Tracking** - UI displays workflow progress (20%, 40%, ..., 100%)
4. **Error Recovery** - FAILED state allows retry without data loss
5. **Business Logic Encapsulation** - Invariants enforced at domain layer

**Example Workflow:**

```
Sync: PENDING (variance = 5000)
  → transitionTo(PARSING) emits ReconciliationStateTransitioned
  → getWorkflowProgress() = 20%
  
Parse: PARSING (250 txns extracted)
  → advanceWorkflow(MATCHING) emits ReconciliationStateTransitioned
  → getWorkflowProgress() = 40%
  
Match: MATCHING (248 matched, 2 unmatched)
  → advanceWorkflow(VARIANCE_RESOLUTION) emits ReconciliationStateTransitioned
  → getWorkflowProgress() = 60%
  
Resolve: VARIANCE_RESOLUTION (5000 pending deposits identified)
  → advanceWorkflow(AUDIT_LOG) emits ReconciliationStateTransitioned
  → getWorkflowProgress() = 80%
  
Audit: AUDIT_LOG (trail recorded)
  → resolveVariance("Deposits confirmed") emits VarianceResolved
  → Status: RESOLVED
  → getWorkflowProgress() = 100%
```

**Trade-offs:**

| Aspect | Chosen | Alternative | Rationale |
|--------|--------|-------------|-----------|
| State Machine | Utility class | Spring State Machine | Simpler, less framework coupling; sufficient for linear workflow |
| Event Emission | Aggregate | Separate event service | DDD; events are domain concern |
| Progress Enum | Hardcoded percentages | Dynamic calculation | Simpler, faster; workflow phases are fixed |

**Related Decisions:**

- ADR-001: Rich Domain Model (state machine is part of domain layer)
- ADR-003: Event-Driven Communication (state transitions are events)

**Risks & Mitigations:**

| Risk | Mitigation |
|------|-----------|
| State explosion | Linear workflow mitigates; only 7 states, 1 entry, 2 exits |
| Transition bugs | Comprehensive unit + integration tests (30+ test cases) |
| Event loss | Events stored in aggregate, persisted to event store |

**Testing:**

- Unit tests: ReconciliationStateMachineTest (11 cases)
- Integration tests: ReconciliationWorkflowIntegrationTest (12 cases)
- E2E scenarios: ReconciliationE2eScenarioTest (8 cases)
- Total coverage: 30+ test cases

**Implementation:**

- `domain/value/ReconciliationStatus.java` - Enum with helpers
- `domain/service/ReconciliationStateMachine.java` - Transition logic
- `domain/aggregate/ReconciliationCycle.java` - Integration with state machine
- `domain/event/ReconciliationStateTransitioned.java` - Event emitted per transition
