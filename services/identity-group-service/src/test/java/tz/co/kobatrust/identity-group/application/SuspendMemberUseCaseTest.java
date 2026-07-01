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
import tz.co.kobatrust.identity_group.api.dto.request.SuspendMemberRequest;
import tz.co.kobatrust.identity_group.api.dto.response.MemberResponse;
import tz.co.kobatrust.identity_group.application.usecase.SuspendMemberUseCase;
import tz.co.kobatrust.identity_group.domain.aggregate.Member;
import tz.co.kobatrust.identity_group.domain.repository.MemberRepository;
import tz.co.kobatrust.identity_group.domain.value.Email;
import tz.co.kobatrust.identity_group.domain.value.MemberStatus;
import tz.co.kobatrust.identity_group.domain.value.Role;
import java.util.HashMap;
import java.util.Map;

@ExtendWith(MockitoExtension.class)
public class SuspendMemberUseCaseTest {

    @Mock
    private MemberRepository memberRepository;

    @InjectMocks
    private SuspendMemberUseCase suspendMemberUseCase;

    @Test
    public void suspendMemberChangeStatusToSuspended() {
        UUID groupId = UUID.randomUUID();
        Member activeMember = Member.create(
            groupId,
            "Bob Smith",
            Email.of("bob@example.com"),
            "+255555555555"
        );
        UUID memberId = activeMember.getId();

        // Create the suspended version by reconstituting with SUSPENDED status
        Map<String, Object> metadata = new HashMap<>();
        Member suspendedMember = Member.reconstitute(
            activeMember.getId(),
            groupId,
            "Bob Smith",
            Email.of("bob@example.com"),
            "+255555555555",
            Role.MEMBER,
            metadata,
            MemberStatus.SUSPENDED
        );

        // Set up findById to return active member first time, then suspended member second time
        when(memberRepository.findById(memberId))
            .thenReturn(Mono.just(activeMember))
            .thenReturn(Mono.just(suspendedMember));
        // save returns Mono.empty (void operation)
        when(memberRepository.save(any(Member.class))).thenReturn(Mono.empty());

        StepVerifier.create(suspendMemberUseCase.execute(new SuspendMemberRequest(memberId)))
            .assertNext(response -> {
                assertEquals(MemberStatus.SUSPENDED, response.status());
                assertEquals("Bob Smith", response.name());
            })
            .verifyComplete();

        verify(memberRepository, times(2)).findById(memberId);
        verify(memberRepository).save(any(Member.class));
    }

    @Test
    public void suspendMemberThrowsExceptionWhenNotFound() {
        UUID memberId = UUID.randomUUID();
        when(memberRepository.findById(memberId)).thenReturn(Mono.empty());

        StepVerifier.create(suspendMemberUseCase.execute(new SuspendMemberRequest(memberId)))
            .expectError(RuntimeException.class)
            .verify();
    }
}
