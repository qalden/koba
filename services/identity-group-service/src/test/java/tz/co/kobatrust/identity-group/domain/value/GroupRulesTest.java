package tz.co.kobatrust.identity_group.domain.value;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

@DisplayName("GroupRules Value Object Tests")
class GroupRulesTest {

    private static final BigDecimal CONTRIBUTION_AMOUNT = BigDecimal.valueOf(100_000);
    private static final BigDecimal INTEREST_RATE = BigDecimal.valueOf(5.0);
    private static final BigDecimal PENALTY_PERCENT = BigDecimal.valueOf(2.5);
    private static final int CYCLE_DAYS = 30;
    private static final BigDecimal LOAN_LIMIT = BigDecimal.valueOf(500_000);

    @Test
    @DisplayName("Should create valid GroupRules with all parameters")
    void testCreateGroupRulesWithValidParameters() {
        GroupRules rules = GroupRules.create(CONTRIBUTION_AMOUNT, INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT);

        assertThat(rules).isNotNull();
        assertThat(rules.getContributionAmount()).isEqualByComparingTo(CONTRIBUTION_AMOUNT);
        assertThat(rules.getInterestRatePercent()).isEqualByComparingTo(INTEREST_RATE);
        assertThat(rules.getPenaltyPercentPerCycle()).isEqualByComparingTo(PENALTY_PERCENT);
        assertThat(rules.getCycleDays()).isEqualTo(CYCLE_DAYS);
        assertThat(rules.getLoanLimit()).isEqualByComparingTo(LOAN_LIMIT);
    }

    @Test
    @DisplayName("Should reject null contribution amount")
    void testRejectNullContributionAmount() {
        assertThatThrownBy(() -> GroupRules.create(null, INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Contribution amount must be positive");
    }

    @Test
    @DisplayName("Should reject negative contribution amount")
    void testRejectNegativeContributionAmount() {
        assertThatThrownBy(() -> GroupRules.create(BigDecimal.valueOf(-1000), INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Contribution amount must be positive");
    }

    @Test
    @DisplayName("Should reject interest rate greater than 100")
    void testRejectInterestRateGreaterThan100() {
        assertThatThrownBy(() -> GroupRules.create(CONTRIBUTION_AMOUNT, BigDecimal.valueOf(150), PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Interest rate must be between 0 and 100");
    }

    @Test
    @DisplayName("Should reject negative interest rate")
    void testRejectNegativeInterestRate() {
        assertThatThrownBy(() -> GroupRules.create(CONTRIBUTION_AMOUNT, BigDecimal.valueOf(-5), PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Interest rate must be between 0 and 100");
    }

    @Test
    @DisplayName("Should reject penalty percent greater than 100")
    void testRejectPenaltyPercentGreaterThan100() {
        assertThatThrownBy(() -> GroupRules.create(CONTRIBUTION_AMOUNT, INTEREST_RATE, BigDecimal.valueOf(150), CYCLE_DAYS, LOAN_LIMIT))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Penalty percent must be between 0 and 100");
    }

    @Test
    @DisplayName("Should reject negative penalty percent")
    void testRejectNegativePenaltyPercent() {
        assertThatThrownBy(() -> GroupRules.create(CONTRIBUTION_AMOUNT, INTEREST_RATE, BigDecimal.valueOf(-5), CYCLE_DAYS, LOAN_LIMIT))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Penalty percent must be between 0 and 100");
    }

    @Test
    @DisplayName("Should reject zero or negative cycle days")
    void testRejectZeroCycleDays() {
        assertThatThrownBy(() -> GroupRules.create(CONTRIBUTION_AMOUNT, INTEREST_RATE, PENALTY_PERCENT, 0, LOAN_LIMIT))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Cycle days must be positive");
    }

    @Test
    @DisplayName("Should reject null loan limit")
    void testRejectNullLoanLimit() {
        assertThatThrownBy(() -> GroupRules.create(CONTRIBUTION_AMOUNT, INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Loan limit must be positive");
    }

    @Test
    @DisplayName("Should reject negative loan limit")
    void testRejectNegativeLoanLimit() {
        assertThatThrownBy(() -> GroupRules.create(CONTRIBUTION_AMOUNT, INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, BigDecimal.valueOf(-500_000)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Loan limit must be positive");
    }

    @Test
    @DisplayName("Should allow zero interest rate")
    void testAllowZeroInterestRate() {
        GroupRules rules = GroupRules.create(CONTRIBUTION_AMOUNT, BigDecimal.ZERO, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT);
        assertThat(rules.getInterestRatePercent()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Should allow zero penalty percent")
    void testAllowZeroPenaltyPercent() {
        GroupRules rules = GroupRules.create(CONTRIBUTION_AMOUNT, INTEREST_RATE, BigDecimal.ZERO, CYCLE_DAYS, LOAN_LIMIT);
        assertThat(rules.getPenaltyPercentPerCycle()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Should be immutable - equals based on values")
    void testEquality() {
        GroupRules rules1 = GroupRules.create(CONTRIBUTION_AMOUNT, INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT);
        GroupRules rules2 = GroupRules.create(CONTRIBUTION_AMOUNT, INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT);

        assertThat(rules1).isEqualTo(rules2);
        assertThat(rules1.hashCode()).isEqualTo(rules2.hashCode());
    }

    @Test
    @DisplayName("Should not equal different rules")
    void testInequality() {
        GroupRules rules1 = GroupRules.create(CONTRIBUTION_AMOUNT, INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT);
        GroupRules rules2 = GroupRules.create(BigDecimal.valueOf(50_000), INTEREST_RATE, PENALTY_PERCENT, CYCLE_DAYS, LOAN_LIMIT);

        assertThat(rules1).isNotEqualTo(rules2);
    }
}
