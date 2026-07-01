package tz.co.kobatrust.identity_group.domain.value;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.assertj.core.api.Assertions.*;

@DisplayName("GroupStatus Enum Tests")
class GroupStatusTest {

    @Test
    void testGroupStatusValues() {
        assertThat(GroupStatus.ACTIVE.getValue()).isEqualTo("ACTIVE");
        assertThat(GroupStatus.INACTIVE.getValue()).isEqualTo("INACTIVE");
        assertThat(GroupStatus.ARCHIVED.getValue()).isEqualTo("ARCHIVED");
    }

    @Test
    void testFromStringActive() {
        GroupStatus status = GroupStatus.fromString("ACTIVE");
        assertThat(status).isEqualTo(GroupStatus.ACTIVE);
    }

    @Test
    void testFromStringInactive() {
        GroupStatus status = GroupStatus.fromString("INACTIVE");
        assertThat(status).isEqualTo(GroupStatus.INACTIVE);
    }

    @Test
    void testFromStringArchived() {
        GroupStatus status = GroupStatus.fromString("ARCHIVED");
        assertThat(status).isEqualTo(GroupStatus.ARCHIVED);
    }

    @Test
    void testFromStringCaseInsensitive() {
        GroupStatus status = GroupStatus.fromString("active");
        assertThat(status).isEqualTo(GroupStatus.ACTIVE);
    }

    @Test
    void testFromStringNull() {
        assertThatThrownBy(() -> GroupStatus.fromString(null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("GroupStatus cannot be null");
    }

    @Test
    void testFromStringUnknown() {
        assertThatThrownBy(() -> GroupStatus.fromString("UNKNOWN"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Unknown group status: UNKNOWN");
    }
}
