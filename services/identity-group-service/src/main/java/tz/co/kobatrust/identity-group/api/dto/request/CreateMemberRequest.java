package tz.co.kobatrust.identity_group.api.dto.request;

import java.util.UUID;

public record CreateMemberRequest(
    UUID groupId,
    String name,
    String email,
    String phone
) {}
