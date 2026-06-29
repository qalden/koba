package tz.co.kobatrust.ledger.api.dto.request;

import java.util.UUID;

public record ListTransactionsRequest(
    UUID groupId
) {}
