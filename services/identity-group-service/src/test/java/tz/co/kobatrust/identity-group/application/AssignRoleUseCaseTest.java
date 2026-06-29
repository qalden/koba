package tz.co.kobatrust.identity_group.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tz.co.kobatrust.identity_group.api.dto.request.AssignRoleRequest;
import tz.co.kobatrust.identity_group.api.dto.response.GroupRoleResponse;
import tz.co.kobatrust.identity_group.application.usecase.AssignRoleUseCase;
import tz.co.kobatrust.identity_group.domain.aggregate.GroupRole;
import tz.co.kobatrust.identity_group.domain.repository.GroupRoleRepository;
import tz.co.kobatrust.identity_group.domain.value.Role;

@ExtendWith(MockitoExtension.class)
public class AssignRoleUseCaseTest {

    @Mock
    private GroupRoleRepository groupRoleRepository;

    @InjectMocks
    private AssignRoleUseCase assignRoleUseCase;

    @Test
    public void assignRolePersistsAndReturnsResponse() {
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        AssignRoleRequest request = new AssignRoleRequest(memberId, groupId, Role.TREASURER);

        GroupRole savedRole = GroupRole.assign(memberId, groupId, Role.TREASURER);

        when(groupRoleRepository.save(any(GroupRole.class))).thenReturn(Mono.empty());
        when(groupRoleRepository.findById(any(UUID.class))).thenReturn(Mono.just(savedRole));

        StepVerifier.create(assignRoleUseCase.execute(request))
            .assertNext(response -> {
                assertEquals(Role.TREASURER, response.role());
                assertEquals(memberId, response.memberId());
                assertEquals(groupId, response.groupId());
            })
            .verifyComplete();

        verify(groupRoleRepository).save(any(GroupRole.class));
        verify(groupRoleRepository).findById(any(UUID.class));
    }
}
