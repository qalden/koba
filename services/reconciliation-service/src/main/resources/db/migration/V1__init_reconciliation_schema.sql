-- Reconciliation Cycles table: tracks book-vs-bank variance resolution
CREATE TABLE reconciliation_cycles (
    id UUID PRIMARY KEY,
    group_id UUID NOT NULL,
    book_balance NUMERIC(15, 2) NOT NULL,
    external_balance NUMERIC(15, 2) NOT NULL,
    variance NUMERIC(15, 2) NOT NULL,
    status VARCHAR(50) NOT NULL,
    synced_at TIMESTAMP NOT NULL,
    resolved_at TIMESTAMP,
    resolution_notes VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT valid_status CHECK (status IN ('PENDING', 'RESOLVED', 'APPROVED_WITH_OVERRIDE')),
    CONSTRAINT variance_equals_calculation CHECK (variance = external_balance - book_balance)
);

CREATE INDEX idx_reconciliation_cycles_group_id ON reconciliation_cycles(group_id);
CREATE INDEX idx_reconciliation_cycles_status ON reconciliation_cycles(status);
CREATE INDEX idx_reconciliation_cycles_synced_at ON reconciliation_cycles(synced_at DESC);

-- Approved Overrides table: tracks negative-pool disbursement approvals
CREATE TABLE approved_overrides (
    id UUID PRIMARY KEY,
    group_id UUID NOT NULL,
    member_id UUID NOT NULL,
    disbursement_amount NUMERIC(15, 2) NOT NULL,
    approved_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    approved_by VARCHAR(100) NOT NULL,
    reason VARCHAR(500),
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT positive_amount CHECK (disbursement_amount > 0),
    CONSTRAINT valid_override_status CHECK (status IN ('ACTIVE', 'EXPIRED', 'USED'))
);

CREATE INDEX idx_approved_overrides_group_id_member_id ON approved_overrides(group_id, member_id);
CREATE INDEX idx_approved_overrides_status ON approved_overrides(status);
CREATE INDEX idx_approved_overrides_expires_at ON approved_overrides(expires_at);
