package tz.co.kobatrust.identity_group.domain.aggregate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import java.math.BigDecimal;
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
    void testEmitsGroupCreatedEvent() {
        Group group = Group.create(GROUP_NAME, CONTRIBUTION_AMOUNT, INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT);
        assertThat(group.getDomainEvents()).hasSize(1);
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
