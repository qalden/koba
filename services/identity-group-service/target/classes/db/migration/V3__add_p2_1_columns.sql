-- Add member_count column to groups table for P2-1 spec compliance
ALTER TABLE identity.groups
ADD COLUMN member_count INTEGER NOT NULL DEFAULT 0;

-- Add constraint for non-negative member_count
ALTER TABLE identity.groups
ADD CONSTRAINT non_negative_member_count CHECK (member_count >= 0);

-- Add status column to groups table (ACTIVE, INACTIVE, ARCHIVED)
ALTER TABLE identity.groups
ADD COLUMN status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE';

-- Add constraint for valid status values
ALTER TABLE identity.groups
ADD CONSTRAINT valid_group_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'ARCHIVED'));

-- Add role column to members table (MEMBER, TREASURER, ADMIN)
ALTER TABLE identity.members
ADD COLUMN role VARCHAR(50) NOT NULL DEFAULT 'MEMBER';

-- Add constraint for valid role values
ALTER TABLE identity.members
ADD CONSTRAINT valid_member_role CHECK (role IN ('MEMBER', 'TREASURER', 'ADMIN'));

-- Add metadata column to members table as JSONB for extensibility
ALTER TABLE identity.members
ADD COLUMN metadata JSONB DEFAULT '{}';
