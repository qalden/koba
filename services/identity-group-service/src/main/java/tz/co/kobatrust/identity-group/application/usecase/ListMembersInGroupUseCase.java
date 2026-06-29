package tz.co.kobatrust.identity_group.application.usecase;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import tz.co.kobatrust.identity_group.api.dto.request.ListMembersInGroupRequest;
import tz.co.kobatrust.identity_group.api.dto.response.MemberResponse;
import tz.co.kobatrust.identity_group.domain.aggregate.Member;
import tz.co.kobatrust.identity_group.domain.repository.MemberRepository;

@Component
public class ListMembersInGroupUseCase {

    private final MemberRepository memberRepository;

    public ListMembersInGroupUseCase(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    public Flux<MemberResponse> execute(ListMembersInGroupRequest request) {
        return memberRepository.findByGroupId(request.groupId())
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
