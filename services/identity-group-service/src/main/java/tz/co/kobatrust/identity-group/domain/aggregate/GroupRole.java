package tz.co.kobatrust.identity_group.domain.aggregate;

import tz.co.kobatrust.identity_group.domain.value.Role;
import java.util.UUID;

public class GroupRole {
    private final UUID id;
    private final UUID memberId;
    private final UUID groupId;
    private final Role role;

    private GroupRole(UUID id, UUID memberId, UUID groupId, Role role) {
        this.id = id;
        this.memberId = memberId;
        this.groupId = groupId;
        this.role = role;
    }

    public static GroupRole assign(UUID memberId, UUID groupId, Role role) {
        if (memberId == null) throw new IllegalArgumentException("Member ID cannot be null");
        if (groupId == null) throw new IllegalArgumentException("Group ID cannot be null");
        if (role == null) throw new IllegalArgumentException("Role cannot be null");
        return new GroupRole(UUID.randomUUID(), memberId, groupId, role);
    }

    public static GroupRole reconstitute(UUID id, UUID memberId, UUID groupId, Role role) {
        if (id == null) throw new IllegalArgumentException("ID cannot be null");
        if (memberId == null) throw new IllegalArgumentException("Member ID cannot be null");
        if (groupId == null) throw new IllegalArgumentException("Group ID cannot be null");
        if (role == null) throw new IllegalArgumentException("Role cannot be null");
        return new GroupRole(id, memberId, groupId, role);
    }

    public UUID getId() { return id; }
    public UUID getMemberId() { return memberId; }
    public UUID getGroupId() { return groupId; }
    public Role getRole() { return role; }
}
