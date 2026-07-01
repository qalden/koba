package tz.co.kobatrust.identity_group.domain.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import tz.co.kobatrust.identity_group.domain.value.GroupRules;
import java.math.BigDecimal;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

@DisplayName("GroupRulesUpdated Event Tests")
class GroupRulesUpdatedTest {

    @Test
    void testCreateEvent() {
        UUID groupId = UUID.randomUUID();
        String groupName = "WANA Trust Fund";

        GroupRules previousRules = GroupRules.create(
            BigDecimal.valueOf(100000.00),
            BigDecimal.valueOf(5.0),
            BigDecimal.valueOf(2.5),
            30,
            BigDecimal.valueOf(500000.00)
        );

        GroupRules newRules = GroupRules.create(
            BigDecimal.valueOf(150000.00),
            BigDecimal.valueOf(5.5),
            BigDecimal.valueOf(3.0),
            30,
            BigDecimal.valueOf(600000.00)
        );

        GroupRulesUpdated event = new GroupRulesUpdated(groupId, groupName, previousRules, newRules);

        assertThat(event.getGroupId()).isEqualTo(groupId);
        assertThat(event.getGroupName()).isEqualTo(groupName);
        assertThat(event.getPreviousRules()).isEqualTo(previousRules);
        assertThat(event.getNewRules()).isEqualTo(newRules);
        assertThat(event.getAggregateId()).isEqualTo(groupId);
        assertThat(event.getAggregateType()).isEqualTo("Group");
        assertThat(event.getEventType()).isEqualTo("GroupRulesUpdated");
    }
}
