package tz.co.kobatrust.identity_group.application.usecase;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.api.dto.response.GroupResponse;
import tz.co.kobatrust.identity_group.domain.aggregate.Group;
import tz.co.kobatrust.identity_group.domain.repository.GroupRepository;

import java.util.UUID;

@Component
public class GetGroupUseCase {

    private final GroupRepository groupRepository;

    public GetGroupUseCase(GroupRepository groupRepository) {
        this.groupRepository = groupRepository;
    }

    public Mono<GroupResponse> execute(UUID groupId) {
        return groupRepository.findById(groupId)
            .switchIfEmpty(Mono.error(new GroupNotFoundException("Group not found with ID: " + groupId)))
            .map(this::toResponse);
    }

    private GroupResponse toResponse(Group group) {
        return new GroupResponse(
            group.getId(),
            group.getName(),
            group.getLoanLimit(),
            group.getContributionAmount(),
            group.getInterestRatePercent(),
            group.getPenaltyPercentPerCycle()
        );
    }
}
