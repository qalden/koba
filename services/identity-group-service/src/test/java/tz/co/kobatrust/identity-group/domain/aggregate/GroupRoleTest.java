package tz.co.kobatrust.identity_group.domain.aggregate;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.identity_group.domain.value.Role;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

public class GroupRoleTest {

    @Test
    public void assignRoleCreatesGroupRoleWithCorrectData() {
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        Role role = Role.TREASURER;

        GroupRole groupRole = GroupRole.assign(memberId, groupId, role);

        assertThat(groupRole.getId()).isNotNull();
        assertThat(groupRole.getMemberId()).isEqualTo(memberId);
        assertThat(groupRole.getGroupId()).isEqualTo(groupId);
        assertThat(groupRole.getRole()).isEqualTo(role);
    }

    @Test
    public void memberRoleCannotWriteReconciliation() {
        assertThat(Role.MEMBER.canWriteReconciliation()).isFalse();
        assertThat(Role.MEMBER.canManageRoles()).isFalse();
    }

    @Test
    public void treasurerRoleCanWriteReconciliationButNotManageRoles() {
        assertThat(Role.TREASURER.canWriteReconciliation()).isTrue();
        assertThat(Role.TREASURER.canManageRoles()).isFalse();
    }

    @Test
    public void adminRoleCanWriteReconciliationAndManageRoles() {
        assertThat(Role.ADMIN.canWriteReconciliation()).isTrue();
        assertThat(Role.ADMIN.canManageRoles()).isTrue();
    }

    @Test
    public void assignRoleThrowsOnNullMemberId() {
        assertThatThrownBy(() -> GroupRole.assign(null, UUID.randomUUID(), Role.MEMBER))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Member ID cannot be null");
    }

    @Test
    public void assignRoleThrowsOnNullGroupId() {
        assertThatThrownBy(() -> GroupRole.assign(UUID.randomUUID(), null, Role.MEMBER))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Group ID cannot be null");
    }

    @Test
    public void assignRoleThrowsOnNullRole() {
        assertThatThrownBy(() -> GroupRole.assign(UUID.randomUUID(), UUID.randomUUID(), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Role cannot be null");
    }
}
