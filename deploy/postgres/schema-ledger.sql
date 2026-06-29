\c kobatrust;

CREATE SCHEMA IF NOT EXISTS ledger;

-- Transactions table
CREATE TABLE IF NOT EXISTS ledger.transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL,
    member_id UUID NOT NULL,
    transaction_type VARCHAR(50) NOT NULL CHECK (transaction_type IN ('CONTRIBUTION', 'LOAN_DISBURSEMENT', 'REPAYMENT', 'INTEREST_ACCRUAL', 'PENALTY_ACCRUAL', 'RECONCILIATION_ADJ')),
    amount DECIMAL(15, 2) NOT NULL CHECK (amount > 0),
    reference_loan_id UUID,
    status VARCHAR(50) NOT NULL DEFAULT 'POSTED' CHECK (status IN ('PENDING', 'POSTED', 'REVERSED')),
    posted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    posted_by UUID,
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT transactions_positive_amount CHECK (amount > 0)
);

CREATE INDEX idx_transactions_group_id ON ledger.transactions(group_id);
CREATE INDEX idx_transactions_member_id ON ledger.transactions(member_id);
CREATE INDEX idx_transactions_posted_at ON ledger.transactions(posted_at);
