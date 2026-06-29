package tz.co.kobatrust.identity_group.infrastructure.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.r2dbc.DataR2dbcTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import reactor.test.StepVerifier;
import tz.co.kobatrust.identity_group.domain.aggregate.Member;
import tz.co.kobatrust.identity_group.domain.value.Email;
import tz.co.kobatrust.identity_group.domain.value.MemberStatus;
import tz.co.kobatrust.identity_group.infrastructure.messaging.NoOpEventPublisher;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@DataR2dbcTest
@Import({MemberRepositoryImpl.class, NoOpEventPublisher.class})
public class MemberRepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15");

    @Autowired
    private MemberRepositoryImpl memberRepository;

    private final UUID GROUP_ID = UUID.randomUUID();
    private final Email TEST_EMAIL = Email.of("test@example.com");

    @Test
    public void saveMemberPersistsSuccessfully() {
        Member member = Member.create(GROUP_ID, "John Doe", TEST_EMAIL, "+255123456789");

        StepVerifier.create(memberRepository.save(member))
            .expectComplete()
            .verify();
    }

    @Test
    public void findByIdRetrievesSavedMember() {
        Member member = Member.create(GROUP_ID, "Jane Smith", Email.of("jane@example.com"), "+255987654321");
        UUID memberId = member.getId();

        StepVerifier.create(memberRepository.save(member)
            .then(memberRepository.findById(memberId)))
            .assertNext(retrieved -> {
                assertThat(retrieved).isNotNull();
                assertThat(retrieved.getName()).isEqualTo("Jane Smith");
                assertThat(retrieved.getEmail().getValue()).isEqualTo("jane@example.com");
            })
            .verifyComplete();
    }

    @Test
    public void findByEmailRetrievesCorrectMember() {
        Email email = Email.of("lookup@example.com");
        Member member = Member.create(GROUP_ID, "Alice Wonder", email, "+255111111111");

        StepVerifier.create(memberRepository.save(member)
            .then(memberRepository.findByEmail(email)))
            .assertNext(retrieved -> {
                assertThat(retrieved).isNotNull();
                assertThat(retrieved.getName()).isEqualTo("Alice Wonder");
            })
            .verifyComplete();
    }

    @Test
    public void findByGroupIdReturnsMembersInGroup() {
        UUID groupId = UUID.randomUUID();
        Member member1 = Member.create(groupId, "Bob", Email.of("bob@example.com"), "+255222222222");
        Member member2 = Member.create(groupId, "Charlie", Email.of("charlie@example.com"), "+255333333333");

        StepVerifier.create(memberRepository.save(member1)
            .then(memberRepository.save(member2))
            .then(memberRepository.findByGroupId(groupId).collectList()))
            .assertNext(members -> {
                assertThat(members).hasSize(2);
                assertThat(members.get(0).getName()).isEqualTo("Bob");
                assertThat(members.get(1).getName()).isEqualTo("Charlie");
            })
            .verifyComplete();
    }

    @Test
    public void suspendMemberStatusChangePersists() {
        Member member = Member.create(GROUP_ID, "David", Email.of("david@example.com"), "+255444444444");
        member.suspend();  // ← Call suspend() to change status
        UUID memberId = member.getId();

        StepVerifier.create(memberRepository.save(member)
            .then(memberRepository.findById(memberId)))
            .assertNext(loaded -> {
                assertThat(loaded.getStatus())
                    .as("Member status should persist as SUSPENDED after suspend() call")
                    .isEqualTo(MemberStatus.SUSPENDED);
            })
            .verifyComplete();
    }
}
