package tz.co.kobatrust.identity_group.domain.aggregate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import tz.co.kobatrust.identity_group.domain.event.MemberCreated;
import tz.co.kobatrust.identity_group.domain.value.Email;
import tz.co.kobatrust.identity_group.domain.value.MemberStatus;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

@DisplayName("Member Aggregate Tests")
class MemberTest {
    private static final UUID GROUP_ID = UUID.randomUUID();
    private static final String VALID_EMAIL = "john.doe@example.com";
    private static final String VALID_PHONE = "+255123456789";
    private static final String MEMBER_NAME = "John Doe";

    @Test
    void testCreateMember() {
        Email email = Email.of(VALID_EMAIL);
        Member member = Member.create(GROUP_ID, MEMBER_NAME, email, VALID_PHONE);
        assertThat(member.getId()).isNotNull();
        assertThat(member.getGroupId()).isEqualTo(GROUP_ID);
        assertThat(member.getName()).isEqualTo(MEMBER_NAME);
        assertThat(member.getEmail()).isEqualTo(email);
        assertThat(member.getPhone()).isEqualTo(VALID_PHONE);
        assertThat(member.getStatus()).isEqualTo(MemberStatus.ACTIVE);
    }

    @Test
    void testEmitsMemberCreatedEvent() {
        Email email = Email.of(VALID_EMAIL);
        Member member = Member.create(GROUP_ID, MEMBER_NAME, email, VALID_PHONE);
        assertThat(member.getDomainEvents()).hasSize(1);
    }

    @Test
    void testSuspendActiveMember() {
        Email email = Email.of(VALID_EMAIL);
        Member member = Member.create(GROUP_ID, MEMBER_NAME, email, VALID_PHONE);
        member.suspend();
        assertThat(member.getStatus()).isEqualTo(MemberStatus.SUSPENDED);
    }

    @Test
    void testActivateSuspendedMember() {
        Email email = Email.of(VALID_EMAIL);
        Member member = Member.create(GROUP_ID, MEMBER_NAME, email, VALID_PHONE);
        member.suspend();
        member.activate();
        assertThat(member.getStatus()).isEqualTo(MemberStatus.ACTIVE);
    }
}
