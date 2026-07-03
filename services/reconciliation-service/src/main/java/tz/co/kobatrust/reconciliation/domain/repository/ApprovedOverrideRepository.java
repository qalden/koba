package tz.co.kobatrust.reconciliation.domain.repository;

import java.util.Optional;
import java.util.UUID;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.reconciliation.domain.aggregate.ApprovedOverride;

public interface ApprovedOverrideRepository {
    Mono<Void> save(ApprovedOverride override);
    Mono<Optional<ApprovedOverride>> findById(UUID id);
    Flux<ApprovedOverride> findActiveByGroupIdAndMemberId(UUID groupId, UUID memberId);
    Flux<ApprovedOverride> findActiveByGroupId(UUID groupId);
}
