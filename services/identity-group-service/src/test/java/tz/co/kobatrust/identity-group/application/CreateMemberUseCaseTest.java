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
import tz.co.kobatrust.identity_group.api.dto.request.CreateMemberRequest;
import tz.co.kobatrust.identity_group.api.dto.response.MemberResponse;
import tz.co.kobatrust.identity_group.application.usecase.CreateMemberUseCase;
import tz.co.kobatrust.identity_group.domain.aggregate.Member;
import tz.co.kobatrust.identity_group.domain.repository.MemberRepository;
import tz.co.kobatrust.identity_group.domain.value.Email;
import tz.co.kobatrust.identity_group.domain.value.MemberStatus;

@ExtendWith(MockitoExtension.class)
public class CreateMemberUseCaseTest {

    @Mock
    private MemberRepository memberRepository;

    @InjectMocks
    private CreateMemberUseCase createMemberUseCase;

    @Test
    public void createMemberPersistsAndReturnsResponse() {
        UUID groupId = UUID.randomUUID();
        CreateMemberRequest request = new CreateMemberRequest(
            groupId,
            "John Doe",
            "john@example.com",
            "+255123456789"
        );

        Member savedMember = Member.create(
            groupId,
            "John Doe",
            Email.of("john@example.com"),
            "+255123456789"
        );

        when(memberRepository.save(any(Member.class))).thenReturn(Mono.empty());
        when(memberRepository.findById(any(UUID.class)))
            .thenReturn(Mono.just(savedMember));

        StepVerifier.create(createMemberUseCase.execute(request))
            .assertNext(response -> {
                assertEquals("John Doe", response.name());
                assertEquals("john@example.com", response.email());
                assertEquals(MemberStatus.ACTIVE, response.status());
            })
            .verifyComplete();

        verify(memberRepository).save(any(Member.class));
        verify(memberRepository).findById(any(UUID.class));
    }
}
