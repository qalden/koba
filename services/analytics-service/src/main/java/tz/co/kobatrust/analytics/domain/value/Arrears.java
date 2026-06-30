package tz.co.kobatrust.analytics.domain.value;

import java.util.Objects;
import java.util.UUID;

public final class Arrears {
    private final UUID memberId;
    private final Money totalOutstanding;
    private final int memberArrearsCount;
    private final int maxDaysOverdue;

    private Arrears(UUID memberId, Money totalOutstanding, int memberArrearsCount, int maxDaysOverdue) {
        if (memberId == null || totalOutstanding == null) {
            throw new IllegalArgumentException("Member ID and total outstanding cannot be null");
        }
        if (memberArrearsCount < 0 || maxDaysOverdue < 0) {
            throw new IllegalArgumentException("Counts cannot be negative");
        }
        if (memberArrearsCount == 0 && (totalOutstanding.isPositive() || maxDaysOverdue > 0)) {
            throw new IllegalArgumentException(
                "Non-zero outstanding or days overdue requires a positive arrears count");
        }
        this.memberId = memberId;
        this.totalOutstanding = totalOutstanding;
        this.memberArrearsCount = memberArrearsCount;
        this.maxDaysOverdue = maxDaysOverdue;
    }

    public static Arrears of(UUID memberId, Money totalOutstanding, int memberArrearsCount, int maxDaysOverdue) {
        return new Arrears(memberId, totalOutstanding, memberArrearsCount, maxDaysOverdue);
    }

    public UUID getMemberId() {
        return memberId;
    }

    public Money getTotalOutstanding() {
        return totalOutstanding;
    }

    public int getMemberArrearsCount() {
        return memberArrearsCount;
    }

    public int getMaxDaysOverdue() {
        return maxDaysOverdue;
    }

    public boolean hasArrears() {
        return memberArrearsCount > 0;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Arrears arrears = (Arrears) o;
        return memberArrearsCount == arrears.memberArrearsCount && maxDaysOverdue == arrears.maxDaysOverdue &&
               Objects.equals(memberId, arrears.memberId) && Objects.equals(totalOutstanding, arrears.totalOutstanding);
    }

    @Override
    public int hashCode() {
        return Objects.hash(memberId, totalOutstanding, memberArrearsCount, maxDaysOverdue);
    }
}
