package tz.co.kobatrust.identity_group.domain.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

@DisplayName("MemberRemovedFromGroup Event Tests")
class MemberRemovedFromGroupTest {

    @Test
    void testCreateEvent() {
        UUID memberId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        String memberName = "John Doe";

        MemberRemovedFromGroup event = new MemberRemovedFromGroup(memberId, groupId, memberName);

        assertThat(event.getMemberId()).isEqualTo(memberId);
        assertThat(event.getGroupId()).isEqualTo(groupId);
        assertThat(event.getMemberName()).isEqualTo(memberName);
        assertThat(event.getAggregateId()).isEqualTo(groupId);
        assertThat(event.getAggregateType()).isEqualTo("Group");
        assertThat(event.getEventType()).isEqualTo("MemberRemovedFromGroup");
    }
}
