package tz.co.kobatrust.identity_group.application.usecase;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.api.dto.request.AddMemberToGroupRequest;
import tz.co.kobatrust.identity_group.api.dto.response.MemberResponse;
import tz.co.kobatrust.identity_group.domain.aggregate.Group;
import tz.co.kobatrust.identity_group.domain.aggregate.Member;
import tz.co.kobatrust.identity_group.domain.repository.GroupRepository;
import tz.co.kobatrust.identity_group.domain.repository.MemberRepository;

@Component
public class AddMemberToGroupUseCase {

    private final MemberRepository memberRepository;
    private final GroupRepository groupRepository;

    public AddMemberToGroupUseCase(MemberRepository memberRepository, GroupRepository groupRepository) {
        this.memberRepository = memberRepository;
        this.groupRepository = groupRepository;
    }

    public Mono<MemberResponse> execute(AddMemberToGroupRequest request) {
        // Verify group exists, then verify member exists, then update both
        return groupRepository.findById(request.groupId())
            .switchIfEmpty(Mono.error(new GroupNotFoundException("Group not found with ID: " + request.groupId())))
            .flatMap(group ->
                memberRepository.findById(request.memberId())
                    .switchIfEmpty(Mono.error(new MemberNotFoundException("Member not found with ID: " + request.memberId())))
                    .flatMap(member -> {
                        member.recordAddedToGroup(request.groupId());
                        group.incrementMemberCount();
                        return groupRepository.save(group)
                            .then(memberRepository.save(member))
                            .then(memberRepository.findById(request.memberId()))
                            .map(this::toResponse);
                    })
            );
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
