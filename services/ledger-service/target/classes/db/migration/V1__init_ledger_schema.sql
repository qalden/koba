CREATE SCHEMA IF NOT EXISTS ledger;

-- Transactions table: Core transaction journal (single source of truth)
CREATE TABLE ledger.transactions (
    id UUID PRIMARY KEY,
    group_id UUID NOT NULL,
    member_id UUID NOT NULL,
    amount DECIMAL(15, 2) NOT NULL,
    type VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    recorded_date DATE NOT NULL,
    CONSTRAINT transactions_positive_amount CHECK (amount > 0),
    CONSTRAINT valid_type CHECK (type IN (
        'CONTRIBUTION',
        'LOAN_DISBURSEMENT',
        'LOAN_REPAYMENT',
        'INTEREST_ACCRUAL',
        'PENALTY_ASSESSMENT'
    )),
    CONSTRAINT valid_status CHECK (status IN ('RECORDED', 'SETTLED', 'REVERSED'))
);

-- Indexes for efficient queries by group, member, and date range
CREATE INDEX idx_transactions_group_id ON ledger.transactions(group_id);
CREATE INDEX idx_transactions_member_id ON ledger.transactions(member_id);
CREATE INDEX idx_transactions_group_member ON ledger.transactions(group_id, member_id);
CREATE INDEX idx_transactions_recorded_date ON ledger.transactions(recorded_date);
CREATE INDEX idx_transactions_type ON ledger.transactions(type);
