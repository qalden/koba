package tz.co.kobatrust.identity_group.domain.value;

public enum Role {
    MEMBER("MEMBER", false, false),
    TREASURER("TREASURER", true, false),
    ADMIN("ADMIN", true, true);

    private final String value;
    private final boolean canWriteReconciliation;
    private final boolean canManageRoles;

    Role(String value, boolean canWriteReconciliation, boolean canManageRoles) {
        this.value = value;
        this.canWriteReconciliation = canWriteReconciliation;
        this.canManageRoles = canManageRoles;
    }

    public String getValue() {
        return value;
    }

    public boolean canWriteReconciliation() {
        return canWriteReconciliation;
    }

    public boolean canManageRoles() {
        return canManageRoles;
    }

    public static Role fromString(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Role cannot be null");
        }
        for (Role role : Role.values()) {
            if (role.value.equalsIgnoreCase(value)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown role: " + value);
    }
}
