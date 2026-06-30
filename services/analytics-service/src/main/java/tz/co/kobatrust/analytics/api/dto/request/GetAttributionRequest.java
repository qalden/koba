package tz.co.kobatrust.analytics.api.dto.request;

import java.util.UUID;

public record GetAttributionRequest(UUID groupId, UUID memberId) {}
