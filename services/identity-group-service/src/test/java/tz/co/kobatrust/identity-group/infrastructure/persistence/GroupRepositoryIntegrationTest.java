package tz.co.kobatrust.identity_group.infrastructure.persistence;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.identity_group.domain.aggregate.Group;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

public class GroupRepositoryIntegrationTest {

    private String groupName;
    private BigDecimal contributionAmount;
    private BigDecimal interestRatePercent;
    private BigDecimal penaltyPercentPerCycle;
    private int cycleDays;
    private BigDecimal loanLimit;

    @BeforeEach
    public void setup() {
        groupName = "WANA Trust Fund";
        contributionAmount = BigDecimal.valueOf(50000);
        interestRatePercent = BigDecimal.valueOf(5.0);
        penaltyPercentPerCycle = BigDecimal.valueOf(5.0);
        cycleDays = 30;
        loanLimit = BigDecimal.valueOf(500000);
    }

    @Test
    public void saveGroupPersistsCorrectly() {
        Group group = Group.create(groupName, contributionAmount, interestRatePercent,
                penaltyPercentPerCycle, cycleDays, loanLimit);
        GroupEntity entity = GroupEntity.fromDomain(group);

        assertThat(entity.getId()).isNotNull();
        assertThat(entity.getName()).isEqualTo(groupName);
        assertThat(entity.getContributionAmount()).isEqualByComparingTo(contributionAmount);
        assertThat(entity.getInterestRatePercent()).isEqualByComparingTo(interestRatePercent);
        assertThat(entity.getLoanLimit()).isEqualByComparingTo(loanLimit);
    }

    @Test
    public void reconstituteGroupPreservesAllFields() {
        UUID groupId = UUID.randomUUID();
        Group group = Group.reconstitute(groupId, groupName, contributionAmount, interestRatePercent,
                penaltyPercentPerCycle, cycleDays, loanLimit);

        assertThat(group.getId()).isEqualTo(groupId);
        assertThat(group.getName()).isEqualTo(groupName);
        assertThat(group.getContributionAmount()).isEqualByComparingTo(contributionAmount);
        assertThat(group.getLoanLimit()).isEqualByComparingTo(loanLimit);
        assertThat(group.getDomainEvents()).isEmpty();
    }

    @Test
    public void toDomainReconstitutesGroupWithoutEvents() {
        Group newGroup = Group.create(groupName, contributionAmount, interestRatePercent,
                penaltyPercentPerCycle, cycleDays, loanLimit);
        GroupEntity entity = GroupEntity.fromDomain(newGroup);

        Group reconstituted = entity.toDomain();

        assertThat(reconstituted.getId()).isEqualTo(entity.getId());
        assertThat(reconstituted.getName()).isEqualTo(groupName);
        assertThat(reconstituted.getLoanLimit()).isEqualByComparingTo(loanLimit);
        assertThat(reconstituted.getDomainEvents()).isEmpty();
    }

    @Test
    public void createGroupGeneratesUUIDAndEvents() {
        Group group = Group.create(groupName, contributionAmount, interestRatePercent,
                penaltyPercentPerCycle, cycleDays, loanLimit);

        assertThat(group.getId()).isNotNull();
        assertThat(group.getLoanLimit()).isEqualByComparingTo(loanLimit);
        assertThat(group.getDomainEvents()).hasSize(1);
        assertThat(group.getDomainEvents().get(0).getAggregateId()).isEqualTo(group.getId());
        assertThat(group.getDomainEvents().get(0).getAggregateType()).isEqualTo("Group");
    }

    @Test
    public void fromDomainIncludesLoanLimit() {
        Group group = Group.create(groupName, contributionAmount, interestRatePercent,
                penaltyPercentPerCycle, cycleDays, loanLimit);
        GroupEntity entity = GroupEntity.fromDomain(group);

        assertThat(entity.getLoanLimit()).isEqualByComparingTo(loanLimit);
    }
}
