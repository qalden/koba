CREATE SCHEMA IF NOT EXISTS ledger;

CREATE TABLE ledger.transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL,
    member_id UUID NOT NULL,
    transaction_type VARCHAR(50) NOT NULL,
    amount DECIMAL(15, 2) NOT NULL,
    reference_loan_id UUID,
    status VARCHAR(50) NOT NULL DEFAULT 'POSTED',
    posted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    posted_by UUID,
    notes VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT transactions_positive_amount CHECK (amount > 0),
    CONSTRAINT valid_transaction_type CHECK (transaction_type IN ('CONTRIBUTION', 'LOAN_DISBURSEMENT', 'REPAYMENT', 'INTEREST_ACCRUAL', 'PENALTY_ACCRUAL', 'RECONCILIATION_ADJ')),
    CONSTRAINT valid_status CHECK (status IN ('PENDING', 'POSTED', 'REVERSED'))
);

CREATE INDEX idx_transactions_group_id ON ledger.transactions(group_id);
CREATE INDEX idx_transactions_member_id ON ledger.transactions(member_id);
CREATE INDEX idx_transactions_posted_at ON ledger.transactions(posted_at);

CREATE TABLE ledger.running_balance (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL UNIQUE,
    as_of_date DATE NOT NULL,
    pool_balance DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_contributions DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_loans_disbursed DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_repayments DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_interest_accrued DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_penalties_accrued DECIMAL(15, 2) NOT NULL DEFAULT 0,
    computed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_running_balance_group_id ON ledger.running_balance(group_id);
