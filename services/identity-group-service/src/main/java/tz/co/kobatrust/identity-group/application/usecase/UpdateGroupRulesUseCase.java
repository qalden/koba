package tz.co.kobatrust.identity_group.application.usecase;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.api.dto.request.UpdateGroupRulesRequest;
import tz.co.kobatrust.identity_group.api.dto.response.GroupResponse;
import tz.co.kobatrust.identity_group.domain.aggregate.Group;
import tz.co.kobatrust.identity_group.domain.repository.GroupRepository;
import tz.co.kobatrust.identity_group.domain.value.GroupRules;

@Component
public class UpdateGroupRulesUseCase {

    private final GroupRepository groupRepository;

    public UpdateGroupRulesUseCase(GroupRepository groupRepository) {
        this.groupRepository = groupRepository;
    }

    public Mono<GroupResponse> execute(UpdateGroupRulesRequest request) {
        return groupRepository.findById(request.groupId())
            .switchIfEmpty(Mono.error(new GroupNotFoundException("Group not found with ID: " + request.groupId())))
            .flatMap(group -> {
                GroupRules newRules = GroupRules.create(
                    request.contributionAmount(),
                    request.interestRatePercent(),
                    request.penaltyPercentPerCycle(),
                    request.cycleDays(),
                    request.loanLimit()
                );
                group.updateRules(newRules);
                return groupRepository.save(group)
                    .then(groupRepository.findById(group.getId()))
                    .map(this::toResponse);
            });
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
