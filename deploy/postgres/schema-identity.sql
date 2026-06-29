\c kobatrust;

CREATE SCHEMA IF NOT EXISTS identity;

-- Members table
CREATE TABLE IF NOT EXISTS identity.members (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    phone VARCHAR(20),
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'SUSPENDED')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_members_group_id ON identity.members(group_id);
CREATE INDEX idx_members_email ON identity.members(email);

-- Groups table
CREATE TABLE IF NOT EXISTS identity.groups (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL UNIQUE,
    contribution_amount DECIMAL(15, 2) NOT NULL CHECK (contribution_amount > 0),
    interest_rate_percent DECIMAL(5, 2) NOT NULL DEFAULT 5.0,
    cycle_days INTEGER NOT NULL DEFAULT 30,
    penalty_percent_per_cycle DECIMAL(5, 2) NOT NULL DEFAULT 5.0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Group roles table
CREATE TABLE IF NOT EXISTS identity.group_roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id UUID NOT NULL,
    member_id UUID NOT NULL,
    role VARCHAR(50) NOT NULL CHECK (role IN ('TREASURER', 'MEMBER', 'ADMIN')),
    granted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    granted_by UUID,
    FOREIGN KEY (member_id) REFERENCES identity.members(id) ON DELETE CASCADE,
    FOREIGN KEY (group_id) REFERENCES identity.groups(id) ON DELETE CASCADE,
    UNIQUE(group_id, member_id)
);

CREATE INDEX idx_group_roles_group_id ON identity.group_roles(group_id);
CREATE INDEX idx_group_roles_member_id ON identity.group_roles(member_id);
