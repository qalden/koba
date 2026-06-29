package tz.co.kobatrust.identity_group.infrastructure.persistence;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.domain.aggregate.Member;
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

    private Mono<Void> publishDomainEvents(Member member) {
        return Flux.fromIterable(member.getDomainEvents())
            .flatMap(eventPublisher::publish)
            .then();
    }
}
