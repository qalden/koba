package tz.co.kobatrust.identity_group.domain.event;

import java.util.UUID;

public final class MemberRemovedFromGroup extends DomainEvent {
    private final UUID memberId;
    private final UUID groupId;
    private final String memberName;

    public MemberRemovedFromGroup(UUID memberId, UUID groupId, String memberName) {
        super(groupId, "Group");
        this.memberId = memberId;
        this.groupId = groupId;
        this.memberName = memberName;
    }

    public UUID getMemberId() {
        return memberId;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public String getMemberName() {
        return memberName;
    }
}
