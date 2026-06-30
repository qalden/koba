package tz.co.kobatrust.analytics.domain.value;

import java.util.Objects;
import java.util.UUID;

public final class ShareOutProjection {
    private final UUID memberId;
    private final String memberName;
    private final Money currentPoolBalance;
    private final Money expectedFutureContributions;
    private final Money projectedShareOutAmount;

    private ShareOutProjection(UUID memberId, String memberName, Money currentPoolBalance,
                               Money expectedFutureContributions, Money projectedShareOutAmount) {
        this.memberId = Objects.requireNonNull(memberId, "Member ID cannot be null");
        this.memberName = Objects.requireNonNull(memberName, "Member name cannot be null");
        this.currentPoolBalance = Objects.requireNonNull(currentPoolBalance, "Current pool balance cannot be null");
        this.expectedFutureContributions = Objects.requireNonNull(expectedFutureContributions, "Expected contributions cannot be null");
        this.projectedShareOutAmount = Objects.requireNonNull(projectedShareOutAmount, "Projected amount cannot be null");
    }

    public static ShareOutProjection of(UUID memberId, String memberName, Money currentPoolBalance,
                                         Money expectedFutureContributions, Money projectedShareOutAmount) {
        return new ShareOutProjection(memberId, memberName, currentPoolBalance, expectedFutureContributions, projectedShareOutAmount);
    }

    public UUID getMemberId() { return memberId; }
    public String getMemberName() { return memberName; }
    public Money getCurrentPoolBalance() { return currentPoolBalance; }
    public Money getExpectedFutureContributions() { return expectedFutureContributions; }
    public Money getProjectedShareOutAmount() { return projectedShareOutAmount; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ShareOutProjection that = (ShareOutProjection) o;
        return Objects.equals(memberId, that.memberId)
            && Objects.equals(currentPoolBalance, that.currentPoolBalance)
            && Objects.equals(expectedFutureContributions, that.expectedFutureContributions)
            && Objects.equals(projectedShareOutAmount, that.projectedShareOutAmount);
    }

    @Override
    public int hashCode() {
        return Objects.hash(memberId, currentPoolBalance,
            expectedFutureContributions, projectedShareOutAmount);
    }
}
