CREATE SCHEMA IF NOT EXISTS identity;

CREATE TABLE identity.groups (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL UNIQUE,
    contribution_amount DECIMAL(15, 2) NOT NULL,
    interest_rate_percent DECIMAL(5, 2) NOT NULL DEFAULT 5.0,
    cycle_days INTEGER NOT NULL DEFAULT 30,
    penalty_percent_per_cycle DECIMAL(5, 2) NOT NULL DEFAULT 5.0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT positive_contribution CHECK (contribution_amount > 0),
    CONSTRAINT valid_interest_rate CHECK (interest_rate_percent >= 0 AND interest_rate_percent <= 100),
    CONSTRAINT positive_cycle_days CHECK (cycle_days > 0)
);

CREATE TABLE identity.members (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL REFERENCES identity.groups(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    phone VARCHAR(20),
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT valid_status CHECK (status IN ('ACTIVE', 'SUSPENDED'))
);

CREATE INDEX idx_members_group_id ON identity.members(group_id);
CREATE INDEX idx_members_email ON identity.members(email);

CREATE TABLE identity.group_roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL REFERENCES identity.groups(id) ON DELETE CASCADE,
    member_id UUID NOT NULL REFERENCES identity.members(id) ON DELETE CASCADE,
    role VARCHAR(50) NOT NULL,
    granted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    granted_by UUID,
    CONSTRAINT valid_role CHECK (role IN ('TREASURER', 'MEMBER', 'ADMIN')),
    UNIQUE(group_id, member_id)
);

CREATE INDEX idx_group_roles_group_id ON identity.group_roles(group_id);
CREATE INDEX idx_group_roles_member_id ON identity.group_roles(member_id);
