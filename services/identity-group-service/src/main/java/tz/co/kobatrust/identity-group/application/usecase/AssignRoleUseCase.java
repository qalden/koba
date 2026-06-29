package tz.co.kobatrust.identity_group.application.usecase;

import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.identity_group.api.dto.request.AssignRoleRequest;
import tz.co.kobatrust.identity_group.api.dto.response.GroupRoleResponse;
import tz.co.kobatrust.identity_group.domain.aggregate.GroupRole;
import tz.co.kobatrust.identity_group.domain.repository.GroupRoleRepository;

@Component
public class AssignRoleUseCase {

    private final GroupRoleRepository groupRoleRepository;

    public AssignRoleUseCase(GroupRoleRepository groupRoleRepository) {
        this.groupRoleRepository = groupRoleRepository;
    }

    public Mono<GroupRoleResponse> execute(AssignRoleRequest request) {
        GroupRole groupRole = GroupRole.assign(
            request.memberId(),
            request.groupId(),
            request.role()
        );
        return groupRoleRepository.save(groupRole)
            .then(groupRoleRepository.findById(groupRole.getId()))
            .switchIfEmpty(Mono.error(
                new IllegalStateException("Failed to save GroupRole")))
            .map(this::toResponse);
    }

    private GroupRoleResponse toResponse(GroupRole groupRole) {
        return new GroupRoleResponse(
            groupRole.getId(),
            groupRole.getMemberId(),
            groupRole.getGroupId(),
            groupRole.getRole()
        );
    }
}
