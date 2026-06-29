\c kobatrust;

CREATE SCHEMA IF NOT EXISTS loan;

-- Loans table
CREATE TABLE IF NOT EXISTS loan.loans (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL,
    borrower_id UUID NOT NULL,
    principal_amount DECIMAL(15, 2) NOT NULL CHECK (principal_amount > 0),
    interest_rate_percent DECIMAL(5, 2) NOT NULL DEFAULT 5.0,
    disbursement_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'OVERDUE', 'SETTLED', 'DEFAULTED')),
    total_interest_due DECIMAL(15, 2) NOT NULL DEFAULT 0 CHECK (total_interest_due >= 0),
    total_interest_paid DECIMAL(15, 2) NOT NULL DEFAULT 0 CHECK (total_interest_paid >= 0),
    total_penalties_due DECIMAL(15, 2) NOT NULL DEFAULT 0 CHECK (total_penalties_due >= 0),
    total_penalties_paid DECIMAL(15, 2) NOT NULL DEFAULT 0 CHECK (total_penalties_paid >= 0),
    total_repaid DECIMAL(15, 2) NOT NULL DEFAULT 0 CHECK (total_repaid >= 0),
    days_overdue INTEGER NOT NULL DEFAULT 0 CHECK (days_overdue >= 0),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_loans_group_id ON loan.loans(group_id);
CREATE INDEX idx_loans_borrower_id ON loan.loans(borrower_id);
CREATE INDEX idx_loans_status ON loan.loans(status);

-- Loan interest accruals table
CREATE TABLE IF NOT EXISTS loan.loan_interest_accruals (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    loan_id UUID NOT NULL,
    cycle_start_date DATE NOT NULL,
    cycle_end_date DATE NOT NULL,
    interest_amount DECIMAL(15, 2) NOT NULL CHECK (interest_amount > 0),
    accrual_status VARCHAR(50) NOT NULL DEFAULT 'ACCRUED' CHECK (accrual_status IN ('ACCRUED', 'PAID', 'WAIVED')),
    accrued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (loan_id) REFERENCES loan.loans(id) ON DELETE CASCADE,
    UNIQUE(loan_id, cycle_start_date)
);

CREATE INDEX idx_loan_interest_accruals_loan_id ON loan.loan_interest_accruals(loan_id);
