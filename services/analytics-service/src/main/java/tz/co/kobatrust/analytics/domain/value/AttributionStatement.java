package tz.co.kobatrust.analytics.domain.value;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class AttributionStatement {
    private final List<MemberStats> memberStats;

    private AttributionStatement(List<MemberStats> memberStats) {
        this.memberStats = Collections.unmodifiableList(
            Objects.requireNonNull(memberStats, "Member stats cannot be null")
        );
    }

    public static AttributionStatement of(List<MemberStats> memberStats) {
        return new AttributionStatement(memberStats);
    }

    public List<MemberStats> getMemberStats() {
        return memberStats;
    }

    public Money getTotalContributions() {
        return memberStats.stream()
            .map(MemberStats::getTotalContributions)
            .reduce(Money.zero(), Money::add);
    }

    public Money getTotalInterestEarned() {
        return memberStats.stream()
            .map(MemberStats::getTotalInterestEarned)
            .reduce(Money.zero(), Money::add);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AttributionStatement that = (AttributionStatement) o;
        return Objects.equals(memberStats, that.memberStats);
    }

    @Override
    public int hashCode() {
        return Objects.hash(memberStats);
    }
}
