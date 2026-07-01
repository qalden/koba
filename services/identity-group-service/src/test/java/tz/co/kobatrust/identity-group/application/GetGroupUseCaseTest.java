package tz.co.kobatrust.identity_group.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tz.co.kobatrust.identity_group.api.dto.response.GroupResponse;
import tz.co.kobatrust.identity_group.application.usecase.GetGroupUseCase;
import tz.co.kobatrust.identity_group.application.usecase.GroupNotFoundException;
import tz.co.kobatrust.identity_group.domain.aggregate.Group;
import tz.co.kobatrust.identity_group.domain.repository.GroupRepository;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class GetGroupUseCaseTest {

    @Mock
    private GroupRepository groupRepository;

    private GetGroupUseCase getGroupUseCase;

    @BeforeEach
    public void setUp() {
        getGroupUseCase = new GetGroupUseCase(groupRepository);
    }

    @Test
    public void getGroupByIdReturnsGroupResponse() {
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

        when(groupRepository.findById(groupId)).thenReturn(Mono.just(group));

        // Act & Assert
        StepVerifier.create(getGroupUseCase.execute(groupId))
            .expectNextMatches(response ->
                response.name().equals("WANA Trust Fund") &&
                response.id().equals(group.getId())
            )
            .verifyComplete();
    }

    @Test
    public void getGroupByIdThrowsExceptionWhenNotFound() {
        // Arrange
        UUID groupId = UUID.randomUUID();
        when(groupRepository.findById(groupId)).thenReturn(Mono.empty());

        // Act & Assert
        StepVerifier.create(getGroupUseCase.execute(groupId))
            .expectError(GroupNotFoundException.class)
            .verify();
    }
}
