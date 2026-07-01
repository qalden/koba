package tz.co.kobatrust.identity_group.domain.repository;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.domain.aggregate.Member;
import tz.co.kobatrust.identity_group.domain.value.Email;
import java.util.UUID;

public interface MemberRepository {
    Mono<Void> save(Member member);
    Mono<Member> findById(UUID id);
    Mono<Member> findByEmail(Email email);
    Flux<Member> findByGroupId(UUID groupId);
    Flux<Member> findAll();

    /**
     * Adds a member to a group and publishes MemberAddedToGroup event.
     */
    Mono<Void> addToGroup(UUID groupId, Member member);

    /**
     * Removes a member from a group and publishes MemberRemovedFromGroup event.
     */
    Mono<Void> removeFromGroup(UUID groupId, UUID memberId);
}
