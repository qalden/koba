package tz.co.kobatrust.identity_group.domain.value;

public enum MemberStatus {
    ACTIVE("ACTIVE"),
    SUSPENDED("SUSPENDED");

    private final String value;

    MemberStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static MemberStatus fromString(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Status cannot be null");
        }
        for (MemberStatus status : MemberStatus.values()) {
            if (status.value.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown status: " + value);
    }
}
