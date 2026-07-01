package tz.co.kobatrust.identity_group.infrastructure.persistence;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.domain.aggregate.Member;
import tz.co.kobatrust.identity_group.domain.event.MemberAddedToGroup;
import tz.co.kobatrust.identity_group.domain.event.MemberRemovedFromGroup;
import tz.co.kobatrust.identity_group.domain.repository.MemberRepository;
import tz.co.kobatrust.identity_group.domain.value.Email;
import tz.co.kobatrust.identity_group.infrastructure.messaging.EventPublisher;
import java.util.UUID;

@Component
public class MemberRepositoryImpl implements MemberRepository {
    private final MemberR2dbcRepository r2dbcRepository;
    private final EventPublisher eventPublisher;

    public MemberRepositoryImpl(MemberR2dbcRepository r2dbcRepository, EventPublisher eventPublisher) {
        this.r2dbcRepository = r2dbcRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public Mono<Void> save(Member member) {
        return r2dbcRepository.save(MemberEntity.fromDomain(member))
            .then(publishDomainEvents(member));
    }

    @Override
    public Mono<Member> findById(UUID id) {
        return r2dbcRepository.findById(id).map(MemberEntity::toDomain);
    }

    @Override
    public Mono<Member> findByEmail(Email email) {
        return r2dbcRepository.findByEmail(email.getValue()).map(MemberEntity::toDomain);
    }

    @Override
    public Flux<Member> findByGroupId(UUID groupId) {
        return r2dbcRepository.findByGroupId(groupId).map(MemberEntity::toDomain);
    }

    @Override
    public Flux<Member> findAll() {
        return r2dbcRepository.findAll().map(MemberEntity::toDomain);
    }

    @Override
    public Mono<Void> addToGroup(UUID groupId, Member member) {
        return save(member)
            .then(publishEvent(new MemberAddedToGroup(member.getId(), groupId, member.getName(), member.getEmail().getValue())));
    }

    @Override
    public Mono<Void> removeFromGroup(UUID groupId, UUID memberId) {
        return findById(memberId)
            .flatMap(member -> r2dbcRepository.deleteById(memberId)
                .then(publishEvent(new MemberRemovedFromGroup(memberId, groupId, member.getName())))
            )
            .onErrorResume(e -> Mono.error(new IllegalStateException("Failed to remove member " + memberId + " from group " + groupId, e)));
    }

    private Mono<Void> publishDomainEvents(Member member) {
        return Flux.fromIterable(member.getDomainEvents())
            .flatMap(eventPublisher::publish)
            .then();
    }

    private Mono<Void> publishEvent(Object event) {
        return eventPublisher.publish(event);
    }
}
