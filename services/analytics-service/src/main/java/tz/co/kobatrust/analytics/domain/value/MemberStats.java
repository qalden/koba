package tz.co.kobatrust.analytics.domain.value;

import java.util.Objects;
import java.util.UUID;

public final class MemberStats {
    private final UUID memberId;
    private final String memberName;
    private final Money totalContributions;
    private final Money totalInterestEarned;
    private final Money totalLoansRequested;
    private final Money totalLoansDisbursed;
    private final Money totalRepaid;
    private final Money totalPenalties;

    private MemberStats(UUID memberId, String memberName, Money totalContributions, Money totalInterestEarned,
                        Money totalLoansRequested, Money totalLoansDisbursed, Money totalRepaid, Money totalPenalties) {
        this.memberId = Objects.requireNonNull(memberId, "Member ID cannot be null");
        this.memberName = Objects.requireNonNull(memberName, "Member name cannot be null");
        this.totalContributions = Objects.requireNonNull(totalContributions, "Total contributions cannot be null");
        this.totalInterestEarned = Objects.requireNonNull(totalInterestEarned, "Total interest earned cannot be null");
        this.totalLoansRequested = Objects.requireNonNull(totalLoansRequested, "Total loans requested cannot be null");
        this.totalLoansDisbursed = Objects.requireNonNull(totalLoansDisbursed, "Total loans disbursed cannot be null");
        this.totalRepaid = Objects.requireNonNull(totalRepaid, "Total repaid cannot be null");
        this.totalPenalties = Objects.requireNonNull(totalPenalties, "Total penalties cannot be null");
    }

    public static MemberStats of(UUID memberId, String memberName, Money totalContributions, Money totalInterestEarned,
                                  Money totalLoansRequested, Money totalLoansDisbursed, Money totalRepaid, Money totalPenalties) {
        return new MemberStats(memberId, memberName, totalContributions, totalInterestEarned,
                              totalLoansRequested, totalLoansDisbursed, totalRepaid, totalPenalties);
    }

    public UUID getMemberId() { return memberId; }
    public String getMemberName() { return memberName; }
    public Money getTotalContributions() { return totalContributions; }
    public Money getTotalInterestEarned() { return totalInterestEarned; }
    public Money getTotalLoansRequested() { return totalLoansRequested; }
    public Money getTotalLoansDisbursed() { return totalLoansDisbursed; }
    public Money getTotalRepaid() { return totalRepaid; }
    public Money getTotalPenalties() { return totalPenalties; }

    public Money getNetPosition() {
        return totalContributions.add(totalInterestEarned).subtract(totalPenalties);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MemberStats that = (MemberStats) o;
        return Objects.equals(memberId, that.memberId)
            && Objects.equals(memberName, that.memberName)
            && Objects.equals(totalContributions, that.totalContributions)
            && Objects.equals(totalInterestEarned, that.totalInterestEarned)
            && Objects.equals(totalLoansRequested, that.totalLoansRequested)
            && Objects.equals(totalLoansDisbursed, that.totalLoansDisbursed)
            && Objects.equals(totalRepaid, that.totalRepaid)
            && Objects.equals(totalPenalties, that.totalPenalties);
    }

    @Override
    public int hashCode() {
        return Objects.hash(memberId, memberName, totalContributions, totalInterestEarned,
            totalLoansRequested, totalLoansDisbursed, totalRepaid, totalPenalties);
    }
}
