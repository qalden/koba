package tz.co.kobatrust.identity_group.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tz.co.kobatrust.identity_group.api.dto.request.AddMemberToGroupRequest;
import tz.co.kobatrust.identity_group.application.usecase.AddMemberToGroupUseCase;
import tz.co.kobatrust.identity_group.application.usecase.GroupNotFoundException;
import tz.co.kobatrust.identity_group.application.usecase.MemberNotFoundException;
import tz.co.kobatrust.identity_group.domain.aggregate.Group;
import tz.co.kobatrust.identity_group.domain.aggregate.Member;
import tz.co.kobatrust.identity_group.domain.repository.GroupRepository;
import tz.co.kobatrust.identity_group.domain.repository.MemberRepository;
import tz.co.kobatrust.identity_group.domain.value.Email;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AddMemberToGroupUseCaseTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private GroupRepository groupRepository;

    private AddMemberToGroupUseCase addMemberToGroupUseCase;

    @BeforeEach
    public void setUp() {
        addMemberToGroupUseCase = new AddMemberToGroupUseCase(memberRepository, groupRepository);
    }

    @Test
    public void addMemberToGroupSuccessfully() {
        // Arrange
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        Group group = Group.create(
            "WANA Trust Fund",
            BigDecimal.valueOf(50000),
            BigDecimal.valueOf(5.0),
            BigDecimal.valueOf(2.0),
            30,
            BigDecimal.valueOf(500000)
        );

        Member member = Member.create(
            groupId,
            "John Doe",
            Email.of("john@example.com"),
            "+255123456789"
        );

        when(groupRepository.findById(groupId)).thenReturn(Mono.just(group));
        when(memberRepository.findById(memberId)).thenReturn(Mono.just(member));
        when(groupRepository.save(any())).thenReturn(Mono.empty());
        when(memberRepository.save(any())).thenReturn(Mono.empty());

        AddMemberToGroupRequest request = new AddMemberToGroupRequest(groupId, memberId);

        // Act & Assert
        StepVerifier.create(addMemberToGroupUseCase.execute(request))
            .expectNextMatches(response ->
                response.name().equals("John Doe") &&
                response.groupId().equals(groupId)
            )
            .verifyComplete();
    }

    @Test
    public void addMemberToGroupThrowsExceptionWhenGroupNotFound() {
        // Arrange
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        when(groupRepository.findById(groupId)).thenReturn(Mono.empty());

        AddMemberToGroupRequest request = new AddMemberToGroupRequest(groupId, memberId);

        // Act & Assert
        StepVerifier.create(addMemberToGroupUseCase.execute(request))
            .expectError(GroupNotFoundException.class)
            .verify();
    }

    @Test
    public void addMemberToGroupThrowsExceptionWhenMemberNotFound() {
        // Arrange
        UUID groupId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        Group group = Group.create(
            "WANA Trust Fund",
            BigDecimal.valueOf(50000),
            BigDecimal.valueOf(5.0),
            BigDecimal.valueOf(2.0),
            30,
            BigDecimal.valueOf(500000)
        );

        when(groupRepository.findById(groupId)).thenReturn(Mono.just(group));
        when(memberRepository.findById(memberId)).thenReturn(Mono.empty());

        AddMemberToGroupRequest request = new AddMemberToGroupRequest(groupId, memberId);

        // Act & Assert
        StepVerifier.create(addMemberToGroupUseCase.execute(request))
            .expectError(MemberNotFoundException.class)
            .verify();
    }
}
