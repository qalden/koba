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
import tz.co.kobatrust.identity_group.api.dto.request.GetMemberRequest;
import tz.co.kobatrust.identity_group.api.dto.response.MemberResponse;
import tz.co.kobatrust.identity_group.application.usecase.GetMemberUseCase;
import tz.co.kobatrust.identity_group.application.usecase.MemberNotFoundException;
import tz.co.kobatrust.identity_group.domain.aggregate.Member;
import tz.co.kobatrust.identity_group.domain.repository.MemberRepository;
import tz.co.kobatrust.identity_group.domain.value.Email;

@ExtendWith(MockitoExtension.class)
public class GetMemberUseCaseTest {

    @Mock
    private MemberRepository memberRepository;

    @InjectMocks
    private GetMemberUseCase getMemberUseCase;

    @Test
    public void getMemberReturnsResponseWhenFound() {
        UUID memberId = UUID.randomUUID();
        Member member = Member.create(
            UUID.randomUUID(),
            "Jane Smith",
            Email.of("jane@example.com"),
            "+255987654321"
        );

        when(memberRepository.findById(memberId)).thenReturn(Mono.just(member));

        StepVerifier.create(getMemberUseCase.execute(new GetMemberRequest(memberId)))
            .assertNext(response -> {
                assertEquals("Jane Smith", response.name());
                assertEquals("jane@example.com", response.email());
            })
            .verifyComplete();
    }

    @Test
    public void getMemberThrowsExceptionWhenNotFound() {
        UUID memberId = UUID.randomUUID();
        when(memberRepository.findById(memberId)).thenReturn(Mono.empty());

        StepVerifier.create(getMemberUseCase.execute(new GetMemberRequest(memberId)))
            .expectError(MemberNotFoundException.class)
            .verify();
    }
}
