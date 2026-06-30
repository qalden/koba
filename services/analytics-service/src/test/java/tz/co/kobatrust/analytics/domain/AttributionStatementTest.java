package tz.co.kobatrust.analytics.domain;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analytics.domain.value.AttributionStatement;
import tz.co.kobatrust.analytics.domain.value.MemberStats;
import tz.co.kobatrust.analytics.domain.value.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class AttributionStatementTest {

    @Test
    public void attributionStatementCreation() {
        UUID memberId = UUID.randomUUID();
        MemberStats stats = MemberStats.of(
            memberId, "Alice",
            Money.of(BigDecimal.valueOf(10000)),
            Money.of(BigDecimal.valueOf(500)),
            Money.of(BigDecimal.valueOf(5000)),
            Money.of(BigDecimal.valueOf(4000)),
            Money.of(BigDecimal.valueOf(1000)),
            Money.of(BigDecimal.valueOf(0))
        );

        AttributionStatement statement = AttributionStatement.of(Arrays.asList(stats));
        assertEquals(1, statement.getMemberStats().size());
        assertEquals(Money.of(BigDecimal.valueOf(10000)), statement.getTotalContributions());
    }

    @Test
    public void totalContributionsAcrossMembers() {
        UUID memberId1 = UUID.randomUUID();
        UUID memberId2 = UUID.randomUUID();

        MemberStats stats1 = MemberStats.of(
            memberId1, "Alice",
            Money.of(BigDecimal.valueOf(10000)),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero()
        );

        MemberStats stats2 = MemberStats.of(
            memberId2, "Bob",
            Money.of(BigDecimal.valueOf(8000)),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero()
        );

        AttributionStatement statement = AttributionStatement.of(Arrays.asList(stats1, stats2));
        assertEquals(Money.of(BigDecimal.valueOf(18000)), statement.getTotalContributions());
    }

    @Test
    public void attributionStatementIsDefensiveCopy() {
        UUID memberId = UUID.randomUUID();
        java.util.List<MemberStats> mutableList = new ArrayList<>();
        mutableList.add(MemberStats.of(
            memberId, "Alice",
            Money.of(BigDecimal.valueOf(10000)),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero()
        ));

        AttributionStatement statement = AttributionStatement.of(mutableList);
        mutableList.clear(); // mutate the original list

        // statement should still have 1 member because it made a defensive copy
        assertEquals(1, statement.getMemberStats().size());
    }
}
