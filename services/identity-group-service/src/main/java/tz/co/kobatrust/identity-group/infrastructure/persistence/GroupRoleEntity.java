package tz.co.kobatrust.identity_group.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import tz.co.kobatrust.identity_group.domain.aggregate.GroupRole;
import tz.co.kobatrust.identity_group.domain.value.Role;

@Table("group_roles")
public class GroupRoleEntity {

    @Id
    private UUID id;

    @Column("member_id")
    private UUID memberId;

    @Column("group_id")
    private UUID groupId;

    @Column("role")
    private String role;

    public GroupRoleEntity() {}

    public GroupRoleEntity(UUID id, UUID memberId, UUID groupId, String role) {
        this.id = id;
        this.memberId = memberId;
        this.groupId = groupId;
        this.role = role;
    }

    public GroupRole toDomain() {
        return GroupRole.reconstitute(
            id,
            memberId,
            groupId,
            Role.fromString(role)
        );
    }

    public static GroupRoleEntity fromDomain(GroupRole groupRole) {
        return new GroupRoleEntity(
            groupRole.getId(),
            groupRole.getMemberId(),
            groupRole.getGroupId(),
            groupRole.getRole().name()
        );
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getMemberId() { return memberId; }
    public void setMemberId(UUID memberId) { this.memberId = memberId; }
    public UUID getGroupId() { return groupId; }
    public void setGroupId(UUID groupId) { this.groupId = groupId; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
}
