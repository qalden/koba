package tz.co.kobatrust.identity_group.domain.aggregate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import tz.co.kobatrust.identity_group.domain.value.GroupRules;
import tz.co.kobatrust.identity_group.domain.value.GroupStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import static org.assertj.core.api.Assertions.*;

@DisplayName("Group Aggregate Tests")
class GroupTest {
    private static final String GROUP_NAME = "WANA Trust Fund";
    private static final BigDecimal CONTRIBUTION_AMOUNT = BigDecimal.valueOf(100000.00);
    private static final BigDecimal INTEREST_RATE = BigDecimal.valueOf(5.0);
    private static final BigDecimal PENALTY_PERCENT = BigDecimal.valueOf(2.5);
    private static final int CYCLE_DAYS = 30;
    private static final BigDecimal LOAN_LIMIT = BigDecimal.valueOf(500000.00);

    @Test
    void testCreateGroup() {
        Group group = Group.create(GROUP_NAME, CONTRIBUTION_AMOUNT, INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT);
        assertThat(group.getId()).isNotNull();
        assertThat(group.getName()).isEqualTo(GROUP_NAME);
        assertThat(group.getContributionAmount()).isEqualTo(CONTRIBUTION_AMOUNT);
        assertThat(group.getInterestRatePercent()).isEqualTo(INTEREST_RATE);
        assertThat(group.getPenaltyPercentPerCycle()).isEqualTo(PENALTY_PERCENT);
        assertThat(group.getCycleDays()).isEqualTo(CYCLE_DAYS);
    }

    @Test
    void testGroupComposesGroupRules() {
        Group group = Group.create(GROUP_NAME, CONTRIBUTION_AMOUNT, INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT);
        assertThat(group.getRules()).isNotNull();
        assertThat(group.getRules().getContributionAmount()).isEqualTo(CONTRIBUTION_AMOUNT);
        assertThat(group.getRules().getInterestRatePercent()).isEqualTo(INTEREST_RATE);
        assertThat(group.getRules().getPenaltyPercentPerCycle()).isEqualTo(PENALTY_PERCENT);
        assertThat(group.getRules().getCycleDays()).isEqualTo(CYCLE_DAYS);
        assertThat(group.getRules().getLoanLimit()).isEqualTo(LOAN_LIMIT);
    }

    @Test
    void testGroupHasMemberCountProperty() {
        Group group = Group.create(GROUP_NAME, CONTRIBUTION_AMOUNT, INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT);
        assertThat(group.getMemberCount()).isEqualTo(0);
    }

    @Test
    void testGroupHasCreatedDateProperty() {
        Group group = Group.create(GROUP_NAME, CONTRIBUTION_AMOUNT, INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT);
        assertThat(group.getCreatedDate()).isNotNull();
        assertThat(group.getCreatedDate()).isBeforeOrEqualTo(LocalDateTime.now());
    }

    @Test
    void testGroupHasStatusProperty() {
        Group group = Group.create(GROUP_NAME, CONTRIBUTION_AMOUNT, INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT);
        assertThat(group.getStatus()).isEqualTo(GroupStatus.ACTIVE);
    }

    @Test
    void testEmitsGroupCreatedEvent() {
        Group group = Group.create(GROUP_NAME, CONTRIBUTION_AMOUNT, INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT);
        assertThat(group.getDomainEvents()).hasSize(1);
    }

    @Test
    void testUpdateRulesEmitsGroupRulesUpdatedEvent() {
        Group group = Group.create(GROUP_NAME, CONTRIBUTION_AMOUNT, INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT);
        group.clearDomainEvents();

        GroupRules newRules = GroupRules.create(
            BigDecimal.valueOf(150000.00),
            BigDecimal.valueOf(5.5),
            BigDecimal.valueOf(3.0),
            30,
            BigDecimal.valueOf(600000.00)
        );
        group.updateRules(newRules);

        assertThat(group.getDomainEvents()).hasSize(1);
        assertThat(group.getRules()).isEqualTo(newRules);
        assertThat(group.getContributionAmount()).isEqualTo(BigDecimal.valueOf(150000.00));
        assertThat(group.getInterestRatePercent()).isEqualTo(BigDecimal.valueOf(5.5));
        assertThat(group.getPenaltyPercentPerCycle()).isEqualTo(BigDecimal.valueOf(3.0));
        assertThat(group.getLoanLimit()).isEqualTo(BigDecimal.valueOf(600000.00));
    }

    @Test
    void testRejectNullName() {
        assertThatThrownBy(() -> Group.create(null, CONTRIBUTION_AMOUNT, INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void testRejectNegativeContributionAmount() {
        assertThatThrownBy(() -> Group.create(GROUP_NAME, BigDecimal.valueOf(-100), INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void testRejectNegativeInterestRate() {
        assertThatThrownBy(() -> Group.create(GROUP_NAME, CONTRIBUTION_AMOUNT, BigDecimal.valueOf(-1), PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
