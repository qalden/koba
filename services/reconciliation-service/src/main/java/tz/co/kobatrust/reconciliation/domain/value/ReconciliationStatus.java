package tz.co.kobatrust.reconciliation.domain.value;

/**
 * ReconciliationStatus: States for the Excel reconciliation workflow.
 *
 * WORKFLOW TRANSITIONS:
 * 1. PARSING: Excel file uploaded, parsing transactions from file
 * 2. MATCHING: Parsed transactions matched against system ledger
 * 3. VARIANCE_RESOLUTION: Unmatched transactions reviewed, variance computed
 * 4. AUDIT_LOG: Resolution finalized, audit trail recorded
 * 5. RESOLVED: Reconciliation complete, variance = 0
 * 6. APPROVED_WITH_OVERRIDE: Reconciliation approved with unresolved variance waiver
 * 7. FAILED: Reconciliation workflow failed, unable to complete
 *
 * INVARIANTS:
 * - Forward progression only (cannot revert to earlier state)
 * - RESOLVED/APPROVED_WITH_OVERRIDE are terminal states
 * - FAILED is a terminal state (cannot recover)
 */
public enum ReconciliationStatus {
    PARSING("File parsing in progress"),
    MATCHING("Matching transactions against ledger"),
    VARIANCE_RESOLUTION("Computing variance, reviewing unmatched items"),
    AUDIT_LOG("Finalizing audit trail"),
    RESOLVED("Reconciliation complete (variance = 0)"),
    APPROVED_WITH_OVERRIDE("Approved with variance waiver"),
    FAILED("Reconciliation workflow failed"),
    PENDING("Legacy: variance pending resolution");

    private final String description;

    ReconciliationStatus(final String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    /**
     * Check if this status is a terminal state (cannot transition further).
     *
     * @return true if terminal
     */
    public boolean isTerminal() {
        return this == RESOLVED || this == APPROVED_WITH_OVERRIDE || this == FAILED;
    }

    /**
     * Check if this status is an active/in-progress state.
     *
     * @return true if in progress
     */
    public boolean isInProgress() {
        return this == PARSING || this == MATCHING || this == VARIANCE_RESOLUTION || this == AUDIT_LOG;
    }
}
