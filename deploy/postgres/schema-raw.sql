-- Schema for raw workbook import (Phase 0 validation)
CREATE SCHEMA raw;

-- Raw transactions table (as-is from workbook)
CREATE TABLE raw.transactions (
    id BIGSERIAL PRIMARY KEY,
    member_id VARCHAR(255),
    transaction_type VARCHAR(50),
    amount DECIMAL(15,2),
    posted_date DATE,
    reference_note VARCHAR(500),
    imported_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Raw members table
CREATE TABLE raw.members (
    id BIGSERIAL PRIMARY KEY,
    member_name VARCHAR(255),
    email VARCHAR(255),
    phone VARCHAR(20),
    imported_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Raw loans table
CREATE TABLE raw.loans (
    id BIGSERIAL PRIMARY KEY,
    borrower_name VARCHAR(255),
    principal_amount DECIMAL(15,2),
    disbursement_date DATE,
    end_date DATE,
    status VARCHAR(50),
    imported_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Variance report (computed)
CREATE TABLE raw.variance_report (
    id BIGSERIAL PRIMARY KEY,
    book_balance DECIMAL(15,2),
    m_koba_balance DECIMAL(15,2),
    variance DECIMAL(15,2),
    computed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
