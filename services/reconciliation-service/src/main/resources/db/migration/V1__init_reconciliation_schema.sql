CREATE SCHEMA IF NOT EXISTS reconciliation;

CREATE TABLE reconciliation.reconciliation_cycles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL,
    m_koba_balance DECIMAL(15, 2) NOT NULL,
    book_balance DECIMAL(15, 2) NOT NULL,
    variance DECIMAL(15, 2) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'UNRESOLVED',
    resolved_at TIMESTAMP,
    resolved_by UUID,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT valid_status CHECK (status IN ('UNRESOLVED', 'RESOLVED', 'OVERRIDDEN'))
);

CREATE INDEX idx_reconciliation_cycles_group_id ON reconciliation.reconciliation_cycles(group_id);
CREATE INDEX idx_reconciliation_cycles_status ON reconciliation.reconciliation_cycles(status);

CREATE TABLE reconciliation.approved_overrides (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reconciliation_cycle_id UUID NOT NULL REFERENCES reconciliation.reconciliation_cycles(id) ON DELETE CASCADE,
    override_type VARCHAR(50) NOT NULL,
    approver_id UUID NOT NULL,
    reason TEXT NOT NULL,
    transaction_id UUID,
    approved_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT valid_override_type CHECK (override_type IN ('NEGATIVE_POOL_DISBURSEMENT', 'VARIANCE_WAIVER'))
);

CREATE INDEX idx_approved_overrides_cycle_id ON reconciliation.approved_overrides(reconciliation_cycle_id);
CREATE INDEX idx_approved_overrides_transaction_id ON reconciliation.approved_overrides(transaction_id);
