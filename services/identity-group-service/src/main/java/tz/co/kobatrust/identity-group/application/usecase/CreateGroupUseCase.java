package tz.co.kobatrust.identity_group.application.usecase;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.api.dto.request.CreateGroupRequest;
import tz.co.kobatrust.identity_group.api.dto.response.GroupResponse;
import tz.co.kobatrust.identity_group.domain.aggregate.Group;
import tz.co.kobatrust.identity_group.domain.repository.GroupRepository;

@Component
public class CreateGroupUseCase {

    private final GroupRepository groupRepository;
    private static final int DEFAULT_CYCLE_DAYS = 30;

    public CreateGroupUseCase(GroupRepository groupRepository) {
        this.groupRepository = groupRepository;
    }

    public Mono<GroupResponse> execute(CreateGroupRequest request) {
        Group group = Group.create(
            request.name(),
            request.contributionAmount(),
            request.interestRatePercent(),
            request.penaltyPercent(),
            DEFAULT_CYCLE_DAYS,
            request.loanLimit()
        );
        return groupRepository.save(group)
            .then(groupRepository.findById(group.getId()))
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
