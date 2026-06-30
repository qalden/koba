package tz.co.kobatrust.analytics.api.dto.request;

import java.util.UUID;

public record GetArrearsRequest(UUID groupId, UUID memberId) {}
