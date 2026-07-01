package tz.co.kobatrust.identity_group.domain.value;

/**
 * Enum representing the lifecycle status of a group.
 */
public enum GroupStatus {
    ACTIVE("ACTIVE"),
    INACTIVE("INACTIVE"),
    ARCHIVED("ARCHIVED");

    private final String value;

    GroupStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static GroupStatus fromString(String value) {
        if (value == null) {
            throw new IllegalArgumentException("GroupStatus cannot be null");
        }
        for (GroupStatus status : GroupStatus.values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown group status: " + value);
    }
}
