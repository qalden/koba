package tz.co.kobatrust.analytics.domain;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analytics.domain.value.MemberStats;
import tz.co.kobatrust.analytics.domain.value.Money;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class MemberStatsTest {

    @Test
    public void memberStatsCreation() {
        UUID memberId = UUID.randomUUID();
        MemberStats stats = MemberStats.of(
            memberId, "Alice",
            Money.of(BigDecimal.valueOf(10000)),
            Money.of(BigDecimal.valueOf(500)),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.of(BigDecimal.valueOf(100))
        );

        assertEquals(memberId, stats.getMemberId());
        assertEquals("Alice", stats.getMemberName());
        assertEquals(Money.of(BigDecimal.valueOf(10000)), stats.getTotalContributions());
    }

    @Test
    public void netPositionWithPositiveBalance() {
        UUID memberId = UUID.randomUUID();
        MemberStats stats = MemberStats.of(
            memberId, "Alice",
            Money.of(BigDecimal.valueOf(10000)), // contributions
            Money.of(BigDecimal.valueOf(500)),   // interest
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.of(BigDecimal.valueOf(100))    // penalties
        );

        Money netPosition = stats.getNetPosition();
        assertEquals(Money.of(BigDecimal.valueOf(10400)), netPosition); // 10000 + 500 - 100
    }

    @Test
    public void netPositionCanBeNegative() {
        UUID memberId = UUID.randomUUID();
        MemberStats stats = MemberStats.of(
            memberId, "Bob",
            Money.of(BigDecimal.valueOf(1000)),   // contributions
            Money.of(BigDecimal.valueOf(100)),    // interest
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.of(BigDecimal.valueOf(5000))    // penalties exceed contributions+interest
        );

        Money netPosition = stats.getNetPosition();
        assertTrue(netPosition.isNegative());
        assertEquals(Money.of(BigDecimal.valueOf(-3900)), netPosition); // 1000 + 100 - 5000
    }

    @Test
    public void netPositionWithZeroValues() {
        UUID memberId = UUID.randomUUID();
        MemberStats stats = MemberStats.of(
            memberId, "Charlie",
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero()
        );

        Money netPosition = stats.getNetPosition();
        assertTrue(netPosition.isZero());
    }

    @Test
    public void memberStatsStructuralEquality() {
        UUID memberId = UUID.randomUUID();
        MemberStats stats1 = MemberStats.of(
            memberId, "Alice",
            Money.of(BigDecimal.valueOf(10000)),
            Money.of(BigDecimal.valueOf(500)),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero()
        );

        MemberStats stats2 = MemberStats.of(
            memberId, "Alice",
            Money.of(BigDecimal.valueOf(10000)),
            Money.of(BigDecimal.valueOf(500)),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero()
        );

        assertEquals(stats1, stats2);
    }

    @Test
    public void memberStatsDifferentContributionsNotEqual() {
        UUID memberId = UUID.randomUUID();
        MemberStats stats1 = MemberStats.of(
            memberId, "Alice",
            Money.of(BigDecimal.valueOf(10000)),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero()
        );

        MemberStats stats2 = MemberStats.of(
            memberId, "Alice",
            Money.of(BigDecimal.valueOf(5000)),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.zero()
        );

        assertNotEquals(stats1, stats2);
    }

    @Test
    public void differentMemberNamesAreNotEqual() {
        UUID memberId = UUID.randomUUID();
        MemberStats stats1 = MemberStats.of(
            memberId, "Alice",
            Money.of(BigDecimal.valueOf(10000)),
            Money.of(BigDecimal.valueOf(500)),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.of(BigDecimal.valueOf(100))
        );

        MemberStats stats2 = MemberStats.of(
            memberId, "Bob",
            Money.of(BigDecimal.valueOf(10000)),
            Money.of(BigDecimal.valueOf(500)),
            Money.zero(),
            Money.zero(),
            Money.zero(),
            Money.of(BigDecimal.valueOf(100))
        );

        assertNotEquals(stats1, stats2);
    }
}
