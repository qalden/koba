package tz.co.kobatrust.identity_group.domain.event;

import tz.co.kobatrust.identity_group.domain.value.GroupRules;
import java.util.UUID;

public final class GroupRulesUpdated extends DomainEvent {
    private final UUID groupId;
    private final String groupName;
    private final GroupRules previousRules;
    private final GroupRules newRules;

    public GroupRulesUpdated(UUID groupId, String groupName, GroupRules previousRules, GroupRules newRules) {
        super(groupId, "Group");
        this.groupId = groupId;
        this.groupName = groupName;
        this.previousRules = previousRules;
        this.newRules = newRules;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public String getGroupName() {
        return groupName;
    }

    public GroupRules getPreviousRules() {
        return previousRules;
    }

    public GroupRules getNewRules() {
        return newRules;
    }
}
