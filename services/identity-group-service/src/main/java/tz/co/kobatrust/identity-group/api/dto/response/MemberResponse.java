package tz.co.kobatrust.identity_group.api.dto.response;

import java.util.UUID;
import tz.co.kobatrust.identity_group.domain.value.MemberStatus;

public record MemberResponse(
    UUID id,
    UUID groupId,
    String name,
    String email,
    String phone,
    MemberStatus status
) {}
