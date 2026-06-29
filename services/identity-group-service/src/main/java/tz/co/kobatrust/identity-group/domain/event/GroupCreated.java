package tz.co.kobatrust.identity_group.domain.event;

import java.math.BigDecimal;
import java.util.UUID;

public final class GroupCreated extends DomainEvent {
    private final UUID groupId;
    private final String groupName;
    private final BigDecimal contributionAmount;
    private final BigDecimal interestRatePercent;

    public GroupCreated(UUID groupId, String groupName, BigDecimal contributionAmount, BigDecimal interestRatePercent) {
        super(groupId, "Group");
        this.groupId = groupId;
        this.groupName = groupName;
        this.contributionAmount = contributionAmount;
        this.interestRatePercent = interestRatePercent;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public String getGroupName() {
        return groupName;
    }

    public BigDecimal getContributionAmount() {
        return contributionAmount;
    }

    public BigDecimal getInterestRatePercent() {
        return interestRatePercent;
    }
}
