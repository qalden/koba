package tz.co.kobatrust.identity_group.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tz.co.kobatrust.identity_group.api.dto.request.CreateGroupRequest;
import tz.co.kobatrust.identity_group.api.dto.response.GroupResponse;
import tz.co.kobatrust.identity_group.application.usecase.CreateGroupUseCase;
import tz.co.kobatrust.identity_group.domain.aggregate.Group;
import tz.co.kobatrust.identity_group.domain.repository.GroupRepository;

@ExtendWith(MockitoExtension.class)
public class CreateGroupUseCaseTest {

    @Mock
    private GroupRepository groupRepository;

    @InjectMocks
    private CreateGroupUseCase createGroupUseCase;

    @Test
    public void createGroupPersistsAndReturnsResponse() {
        CreateGroupRequest request = new CreateGroupRequest(
            "WANA Trust Fund",
            BigDecimal.valueOf(1_000_000),
            BigDecimal.valueOf(100_000),
            BigDecimal.valueOf(5.0),
            BigDecimal.valueOf(2.0)
        );

        Group savedGroup = Group.create(
            "WANA Trust Fund",
            BigDecimal.valueOf(100_000),
            BigDecimal.valueOf(5.0),
            BigDecimal.valueOf(2.0),
            30,
            BigDecimal.valueOf(1_000_000)
        );

        when(groupRepository.save(any(Group.class))).thenReturn(Mono.empty());
        when(groupRepository.findById(any(UUID.class))).thenReturn(Mono.just(savedGroup));

        StepVerifier.create(createGroupUseCase.execute(request))
            .assertNext(response -> {
                assertEquals("WANA Trust Fund", response.name());
                assertEquals(0, BigDecimal.valueOf(1_000_000).compareTo(response.loanLimit()));
            })
            .verifyComplete();

        verify(groupRepository).save(any(Group.class));
        verify(groupRepository).findById(any(UUID.class));
    }
}
