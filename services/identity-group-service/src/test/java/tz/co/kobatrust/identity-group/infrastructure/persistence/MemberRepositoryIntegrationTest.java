package tz.co.kobatrust.identity_group.infrastructure.persistence;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.identity_group.domain.aggregate.Member;
import tz.co.kobatrust.identity_group.domain.value.Email;
import tz.co.kobatrust.identity_group.domain.value.MemberStatus;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

public class MemberRepositoryIntegrationTest {

    private UUID groupId;
    private String memberName;
    private Email email;
    private String phone;

    @BeforeEach
    public void setup() {
        groupId = UUID.randomUUID();
        memberName = "John Doe";
        email = Email.of("john@example.com");
        phone = "+255712345678";
    }

    @Test
    public void saveMemberPersistsCorrectly() {
        Member member = Member.create(groupId, memberName, email, phone);
        MemberEntity entity = MemberEntity.fromDomain(member);

        assertThat(entity.getId()).isNotNull();
        assertThat(entity.getGroupId()).isEqualTo(groupId);
        assertThat(entity.getName()).isEqualTo(memberName);
        assertThat(entity.getEmail()).isEqualTo("john@example.com");
        assertThat(entity.getPhone()).isEqualTo(phone);
        assertThat(entity.getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    public void reconstituteeMemberDoesNotGenerateNewId() {
        UUID memberId = UUID.randomUUID();
        Member member = Member.reconstitute(memberId, groupId, memberName, email, phone, MemberStatus.ACTIVE);

        assertThat(member.getId()).isEqualTo(memberId);
        assertThat(member.getDomainEvents()).isEmpty();
    }

    @Test
    public void reconstructeMemberPreservesStatus() {
        UUID memberId = UUID.randomUUID();
        Member suspended = Member.reconstitute(memberId, groupId, memberName, email, phone, MemberStatus.SUSPENDED);

        assertThat(suspended.getStatus()).isEqualTo(MemberStatus.SUSPENDED);
    }

    @Test
    public void toDomainReconstitutesWithoutEvents() {
        Member newMember = Member.create(groupId, memberName, email, phone);
        MemberEntity entity = MemberEntity.fromDomain(newMember);

        Member reconstituted = entity.toDomain();

        assertThat(reconstituted.getId()).isEqualTo(entity.getId());
        assertThat(reconstituted.getGroupId()).isEqualTo(groupId);
        assertThat(reconstituted.getName()).isEqualTo(memberName);
        assertThat(reconstituted.getDomainEvents()).isEmpty();
    }

    @Test
    public void createMemberGeneratesUUIDAndEvents() {
        Member member = Member.create(groupId, memberName, email, phone);

        assertThat(member.getId()).isNotNull();
        assertThat(member.getDomainEvents()).hasSize(1);
        assertThat(member.getDomainEvents().get(0).getAggregateId()).isEqualTo(member.getId());
        assertThat(member.getDomainEvents().get(0).getAggregateType()).isEqualTo("Member");
    }
}
