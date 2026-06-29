package tz.co.kobatrust.identity_group.api.dto.response;

import java.util.UUID;
import tz.co.kobatrust.identity_group.domain.value.Role;

public record GroupRoleResponse(
    UUID id,
    UUID memberId,
    UUID groupId,
    Role role
) {}
