package tz.co.kobatrust.identity_group.api.dto.request;

import java.util.UUID;
import tz.co.kobatrust.identity_group.domain.value.Role;

public record AssignRoleRequest(
    UUID memberId,
    UUID groupId,
    Role role
) {}
