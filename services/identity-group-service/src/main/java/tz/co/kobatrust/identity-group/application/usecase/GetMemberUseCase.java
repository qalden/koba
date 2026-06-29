package tz.co.kobatrust.identity_group.application.usecase;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.api.dto.request.GetMemberRequest;
import tz.co.kobatrust.identity_group.api.dto.response.MemberResponse;
import tz.co.kobatrust.identity_group.domain.aggregate.Member;
import tz.co.kobatrust.identity_group.domain.repository.MemberRepository;

@Component
public class GetMemberUseCase {

    private final MemberRepository memberRepository;

    public GetMemberUseCase(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    public Mono<MemberResponse> execute(GetMemberRequest request) {
        return memberRepository.findById(request.id())
            .switchIfEmpty(Mono.error(
                new MemberNotFoundException("Member not found: " + request.id())))
            .map(this::toResponse);
    }

    private MemberResponse toResponse(Member member) {
        return new MemberResponse(
            member.getId(),
            member.getGroupId(),
            member.getName(),
            member.getEmail().getValue(),
            member.getPhone(),
            member.getStatus()
        );
    }
}
