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
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;
import tz.co.kobatrust.identity_group.api.dto.request.ListMembersInGroupRequest;
import tz.co.kobatrust.identity_group.api.dto.response.MemberResponse;
import tz.co.kobatrust.identity_group.application.usecase.ListMembersInGroupUseCase;
import tz.co.kobatrust.identity_group.domain.aggregate.Member;
import tz.co.kobatrust.identity_group.domain.repository.MemberRepository;
import tz.co.kobatrust.identity_group.domain.value.Email;

@ExtendWith(MockitoExtension.class)
public class ListMembersInGroupUseCaseTest {

    @Mock
    private MemberRepository memberRepository;

    @InjectMocks
    private ListMembersInGroupUseCase listMembersInGroupUseCase;

    @Test
    public void listMembersInGroupReturnsAllMembers() {
        UUID groupId = UUID.randomUUID();
        Member member1 = Member.create(groupId, "Alice", Email.of("alice@example.com"), "+255111111111");
        Member member2 = Member.create(groupId, "Bob", Email.of("bob@example.com"), "+255222222222");

        when(memberRepository.findByGroupId(groupId))
            .thenReturn(Flux.just(member1, member2));

        StepVerifier.create(
            listMembersInGroupUseCase.execute(new ListMembersInGroupRequest(groupId)).collectList()
        )
            .assertNext(responses -> {
                assertEquals(2, responses.size());
                assertEquals("Alice", responses.get(0).name());
                assertEquals("Bob", responses.get(1).name());
            })
            .verifyComplete();
    }

    @Test
    public void listMembersInGroupReturnsEmptyWhenNoMembers() {
        UUID groupId = UUID.randomUUID();
        when(memberRepository.findByGroupId(groupId)).thenReturn(Flux.empty());

        StepVerifier.create(
            listMembersInGroupUseCase.execute(new ListMembersInGroupRequest(groupId)).collectList()
        )
            .assertNext(responses -> assertEquals(0, responses.size()))
            .verifyComplete();
    }
}
