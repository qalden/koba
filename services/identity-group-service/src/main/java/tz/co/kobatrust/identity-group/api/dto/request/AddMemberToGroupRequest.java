package tz.co.kobatrust.identity_group.api.dto.request;

import java.util.UUID;

public record AddMemberToGroupRequest(
    UUID groupId,
    UUID memberId
) {}
