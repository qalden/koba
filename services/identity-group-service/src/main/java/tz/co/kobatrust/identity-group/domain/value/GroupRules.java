package tz.co.kobatrust.identity_group.domain.value;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Immutable value object representing group financial rules.
 * Encapsulates contribution amount, interest rate, penalty, cycle length, and loan limits.
 */
public final class GroupRules {
    private final BigDecimal contributionAmount;
    private final BigDecimal interestRatePercent;
    private final BigDecimal penaltyPercentPerCycle;
    private final int cycleDays;
    private final BigDecimal loanLimit;

    private GroupRules(BigDecimal contributionAmount, BigDecimal interestRatePercent,
                      BigDecimal penaltyPercentPerCycle, int cycleDays, BigDecimal loanLimit) {
        this.contributionAmount = contributionAmount;
        this.interestRatePercent = interestRatePercent;
        this.penaltyPercentPerCycle = penaltyPercentPerCycle;
        this.cycleDays = cycleDays;
        this.loanLimit = loanLimit;
    }

    /**
     * Factory method to create GroupRules with validation.
     */
    public static GroupRules create(BigDecimal contributionAmount, BigDecimal interestRatePercent,
                                   BigDecimal penaltyPercentPerCycle, int cycleDays, BigDecimal loanLimit) {
        if (contributionAmount == null || contributionAmount.signum() <= 0) {
            throw new IllegalArgumentException("Contribution amount must be positive");
        }
        if (interestRatePercent == null || interestRatePercent.signum() < 0 ||
            interestRatePercent.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Interest rate must be between 0 and 100");
        }
        if (penaltyPercentPerCycle == null || penaltyPercentPerCycle.signum() < 0 ||
            penaltyPercentPerCycle.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Penalty percent must be between 0 and 100");
        }
        if (cycleDays <= 0) {
            throw new IllegalArgumentException("Cycle days must be positive");
        }
        if (loanLimit == null || loanLimit.signum() <= 0) {
            throw new IllegalArgumentException("Loan limit must be positive");
        }

        return new GroupRules(contributionAmount, interestRatePercent, penaltyPercentPerCycle, cycleDays, loanLimit);
    }

    public BigDecimal getContributionAmount() {
        return contributionAmount;
    }

    public BigDecimal getInterestRatePercent() {
        return interestRatePercent;
    }

    public BigDecimal getPenaltyPercentPerCycle() {
        return penaltyPercentPerCycle;
    }

    public int getCycleDays() {
        return cycleDays;
    }

    public BigDecimal getLoanLimit() {
        return loanLimit;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GroupRules that = (GroupRules) o;
        return cycleDays == that.cycleDays &&
            Objects.equals(contributionAmount, that.contributionAmount) &&
            Objects.equals(interestRatePercent, that.interestRatePercent) &&
            Objects.equals(penaltyPercentPerCycle, that.penaltyPercentPerCycle) &&
            Objects.equals(loanLimit, that.loanLimit);
    }

    @Override
    public int hashCode() {
        return Objects.hash(contributionAmount, interestRatePercent, penaltyPercentPerCycle, cycleDays, loanLimit);
    }

    @Override
    public String toString() {
        return "GroupRules{" +
            "contributionAmount=" + contributionAmount +
            ", interestRatePercent=" + interestRatePercent +
            ", penaltyPercentPerCycle=" + penaltyPercentPerCycle +
            ", cycleDays=" + cycleDays +
            ", loanLimit=" + loanLimit +
            '}';
    }
}
