-- Add loan_limit column to groups table
ALTER TABLE identity.groups
ADD COLUMN loan_limit NUMERIC(15, 2) NOT NULL DEFAULT 500000;

-- Add constraint for positive loan_limit
ALTER TABLE identity.groups
ADD CONSTRAINT positive_loan_limit CHECK (loan_limit > 0);
