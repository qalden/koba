package tz.co.kobatrust.identity_group.domain.event;

import java.util.UUID;

public final class MemberAddedToGroup extends DomainEvent {
    private final UUID memberId;
    private final UUID groupId;
    private final String memberName;
    private final String memberEmail;

    public MemberAddedToGroup(UUID memberId, UUID groupId, String memberName, String memberEmail) {
        super(groupId, "Group");
        this.memberId = memberId;
        this.groupId = groupId;
        this.memberName = memberName;
        this.memberEmail = memberEmail;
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

    public String getMemberEmail() {
        return memberEmail;
    }
}
