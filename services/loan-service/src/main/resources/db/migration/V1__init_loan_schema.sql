CREATE SCHEMA IF NOT EXISTS loan;

CREATE TABLE loan.loans (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL,
    borrower_id UUID NOT NULL,
    principal_amount DECIMAL(15, 2) NOT NULL,
    interest_rate_percent DECIMAL(5, 2) NOT NULL DEFAULT 5.0,
    disbursement_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    total_interest_due DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_interest_paid DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_penalties_due DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_penalties_paid DECIMAL(15, 2) NOT NULL DEFAULT 0,
    total_repaid DECIMAL(15, 2) NOT NULL DEFAULT 0,
    days_overdue INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT positive_principal CHECK (principal_amount > 0),
    CONSTRAINT valid_status CHECK (status IN ('ACTIVE', 'OVERDUE', 'SETTLED', 'DEFAULTED')),
    CONSTRAINT non_negative_amounts CHECK (total_interest_due >= 0 AND total_interest_paid >= 0 AND total_penalties_due >= 0 AND total_penalties_paid >= 0 AND total_repaid >= 0),
    CONSTRAINT non_negative_days_overdue CHECK (days_overdue >= 0)
);

CREATE INDEX idx_loans_group_id ON loan.loans(group_id);
CREATE INDEX idx_loans_borrower_id ON loan.loans(borrower_id);
CREATE INDEX idx_loans_status ON loan.loans(status);

CREATE TABLE loan.loan_interest_accruals (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    loan_id UUID NOT NULL REFERENCES loan.loans(id) ON DELETE CASCADE,
    cycle_start_date DATE NOT NULL,
    cycle_end_date DATE NOT NULL,
    interest_amount DECIMAL(15, 2) NOT NULL,
    accrual_status VARCHAR(50) NOT NULL DEFAULT 'ACCRUED',
    accrued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT positive_interest CHECK (interest_amount > 0),
    CONSTRAINT valid_accrual_status CHECK (accrual_status IN ('ACCRUED', 'PAID', 'WAIVED')),
    UNIQUE(loan_id, cycle_start_date)
);

CREATE INDEX idx_loan_interest_accruals_loan_id ON loan.loan_interest_accruals(loan_id);
