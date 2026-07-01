package tz.co.kobatrust.identity_group.infrastructure.persistence;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.domain.aggregate.Member;
import tz.co.kobatrust.identity_group.domain.repository.GroupRepository;
import tz.co.kobatrust.identity_group.domain.repository.MemberRepository;
import tz.co.kobatrust.identity_group.domain.value.Email;
import tz.co.kobatrust.identity_group.infrastructure.messaging.EventPublisher;
import java.util.UUID;

@Component
public class MemberRepositoryImpl implements MemberRepository {
    private final MemberR2dbcRepository r2dbcRepository;
    private final GroupRepository groupRepository;
    private final MetadataConverter metadataConverter;
    private final EventPublisher eventPublisher;

    public MemberRepositoryImpl(MemberR2dbcRepository r2dbcRepository, GroupRepository groupRepository,
                               MetadataConverter metadataConverter, EventPublisher eventPublisher) {
        this.r2dbcRepository = r2dbcRepository;
        this.groupRepository = groupRepository;
        this.metadataConverter = metadataConverter;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public Mono<Void> save(Member member) {
        return r2dbcRepository.save(MemberEntity.fromDomain(member, metadataConverter))
            .then(publishDomainEvents(member));
    }

    @Override
    public Mono<Member> findById(UUID id) {
        return r2dbcRepository.findById(id).map(entity -> entity.toDomain(metadataConverter));
    }

    @Override
    public Mono<Member> findByEmail(Email email) {
        return r2dbcRepository.findByEmail(email.getValue()).map(entity -> entity.toDomain(metadataConverter));
    }

    @Override
    public Flux<Member> findByGroupId(UUID groupId) {
        return r2dbcRepository.findByGroupId(groupId).map(entity -> entity.toDomain(metadataConverter));
    }

    @Override
    public Flux<Member> findAll() {
        return r2dbcRepository.findAll().map(entity -> entity.toDomain(metadataConverter));
    }

    @Override
    public Mono<Void> addToGroup(UUID groupId, Member member) {
        member.recordAddedToGroup(groupId);
        return save(member)
            .then(groupRepository.incrementMemberCount(groupId));
    }

    @Override
    public Mono<Void> removeFromGroup(UUID groupId, UUID memberId) {
        return findById(memberId)
            .flatMap(member -> {
                member.recordRemovedFromGroup(groupId);
                return r2dbcRepository.deleteById(memberId)
                    .then(publishDomainEvents(member))
                    .then(groupRepository.decrementMemberCount(groupId));
            })
            .onErrorResume(e -> Mono.error(new IllegalStateException("Failed to remove member " + memberId + " from group " + groupId, e)));
    }

    private Mono<Void> publishDomainEvents(Member member) {
        return Flux.fromIterable(member.getDomainEvents())
            .flatMap(eventPublisher::publish)
            .then();
    }
}
