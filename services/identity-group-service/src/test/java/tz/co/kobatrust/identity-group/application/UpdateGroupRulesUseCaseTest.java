package tz.co.kobatrust.identity_group.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tz.co.kobatrust.identity_group.api.dto.request.UpdateGroupRulesRequest;
import tz.co.kobatrust.identity_group.api.dto.response.GroupResponse;
import tz.co.kobatrust.identity_group.application.usecase.GroupNotFoundException;
import tz.co.kobatrust.identity_group.application.usecase.UpdateGroupRulesUseCase;
import tz.co.kobatrust.identity_group.domain.aggregate.Group;
import tz.co.kobatrust.identity_group.domain.repository.GroupRepository;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UpdateGroupRulesUseCaseTest {

    @Mock
    private GroupRepository groupRepository;

    private UpdateGroupRulesUseCase updateGroupRulesUseCase;

    @BeforeEach
    public void setUp() {
        updateGroupRulesUseCase = new UpdateGroupRulesUseCase(groupRepository);
    }

    @Test
    public void updateGroupRulesSuccessfully() {
        // Arrange
        UUID groupId = UUID.randomUUID();

        Group group = Group.create(
            "WANA Trust Fund",
            BigDecimal.valueOf(50000),
            BigDecimal.valueOf(5.0),
            BigDecimal.valueOf(2.0),
            30,
            BigDecimal.valueOf(500000)
        );

        UpdateGroupRulesRequest request = new UpdateGroupRulesRequest(
            groupId,
            BigDecimal.valueOf(60000),
            BigDecimal.valueOf(6.0),
            BigDecimal.valueOf(3.0),
            30,
            BigDecimal.valueOf(600000)
        );

        Group updatedGroup = Group.reconstitute(
            group.getId(),
            group.getName(),
            group.getRules(),
            group.getMemberCount(),
            group.getCreatedDate(),
            group.getStatus()
        );

        when(groupRepository.findById(groupId)).thenReturn(Mono.just(group));
        when(groupRepository.save(any())).thenReturn(Mono.empty());
        when(groupRepository.findById(group.getId())).thenReturn(Mono.just(updatedGroup));

        // Act & Assert
        StepVerifier.create(updateGroupRulesUseCase.execute(request))
            .expectNextMatches(response ->
                response.id().equals(group.getId()) &&
                response.name().equals("WANA Trust Fund")
            )
            .verifyComplete();
    }

    @Test
    public void updateGroupRulesThrowsExceptionWhenGroupNotFound() {
        // Arrange
        UUID groupId = UUID.randomUUID();

        when(groupRepository.findById(groupId)).thenReturn(Mono.empty());

        UpdateGroupRulesRequest request = new UpdateGroupRulesRequest(
            groupId,
            BigDecimal.valueOf(60000),
            BigDecimal.valueOf(6.0),
            BigDecimal.valueOf(3.0),
            30,
            BigDecimal.valueOf(600000)
        );

        // Act & Assert
        StepVerifier.create(updateGroupRulesUseCase.execute(request))
            .expectError(GroupNotFoundException.class)
            .verify();
    }
}
