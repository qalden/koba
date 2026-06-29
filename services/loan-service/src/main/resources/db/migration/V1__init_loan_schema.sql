CREATE TABLE loans (
    id UUID PRIMARY KEY,
    borrower_id UUID NOT NULL,
    group_id UUID NOT NULL,
    principal NUMERIC(15,2) NOT NULL CHECK (principal >= 0),
    interest_rate_percent NUMERIC(5,2) NOT NULL CHECK (interest_rate_percent > 0),
    cycle_days INTEGER NOT NULL CHECK (cycle_days > 0),
    disbursement_date DATE NOT NULL,
    end_date DATE NOT NULL,
    penalty_flat_fee NUMERIC(15,2) NOT NULL DEFAULT 0 CHECK (penalty_flat_fee >= 0),
    penalty_percentage NUMERIC(5,2) NOT NULL DEFAULT 0 CHECK (penalty_percentage >= 0),
    total_interest_due NUMERIC(15,2) NOT NULL DEFAULT 0 CHECK (total_interest_due >= 0),
    total_penalties_due NUMERIC(15,2) NOT NULL DEFAULT 0 CHECK (total_penalties_due >= 0),
    total_repaid NUMERIC(15,2) NOT NULL DEFAULT 0 CHECK (total_repaid >= 0),
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_loans_borrower_id ON loans(borrower_id);
CREATE INDEX idx_loans_group_id ON loans(group_id);
CREATE INDEX idx_loans_status ON loans(status);
