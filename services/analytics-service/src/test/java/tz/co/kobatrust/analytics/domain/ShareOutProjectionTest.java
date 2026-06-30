package tz.co.kobatrust.analytics.domain;

import org.junit.jupiter.api.Test;
import tz.co.kobatrust.analytics.domain.value.Money;
import tz.co.kobatrust.analytics.domain.value.ShareOutProjection;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ShareOutProjectionTest {

    @Test
    public void shareOutProjectionCreation() {
        UUID memberId = UUID.randomUUID();
        Money poolBalance = Money.of(BigDecimal.valueOf(50000));
        Money futureContribs = Money.of(BigDecimal.valueOf(5000));
        Money projected = Money.of(BigDecimal.valueOf(55000));

        ShareOutProjection projection = ShareOutProjection.of(
            memberId, "Alice", poolBalance, futureContribs, projected
        );

        assertEquals(memberId, projection.getMemberId());
        assertEquals("Alice", projection.getMemberName());
        assertEquals(projected, projection.getProjectedShareOutAmount());
    }

    @Test
    public void shareOutProjectionEquality() {
        UUID memberId = UUID.randomUUID();
        ShareOutProjection p1 = ShareOutProjection.of(
            memberId, "Alice",
            Money.of(BigDecimal.valueOf(50000)),
            Money.of(BigDecimal.valueOf(5000)),
            Money.of(BigDecimal.valueOf(55000))
        );

        ShareOutProjection p2 = ShareOutProjection.of(
            memberId, "Alice",
            Money.of(BigDecimal.valueOf(50000)),
            Money.of(BigDecimal.valueOf(5000)),
            Money.of(BigDecimal.valueOf(55000))
        );

        assertEquals(p1, p2);
    }

    @Test
    public void shareOutProjectionScaleInsensitiveMoneyEquality() {
        UUID memberId = UUID.randomUUID();
        Money projected1 = Money.of(BigDecimal.valueOf(55000)).divide(BigDecimal.valueOf(1)); // scale 2
        Money projected2 = Money.of(BigDecimal.valueOf(55000)); // scale 0

        ShareOutProjection p1 = ShareOutProjection.of(
            memberId, "Alice",
            Money.of(BigDecimal.valueOf(50000)),
            Money.of(BigDecimal.valueOf(5000)),
            projected1
        );

        ShareOutProjection p2 = ShareOutProjection.of(
            memberId, "Alice",
            Money.of(BigDecimal.valueOf(50000)),
            Money.of(BigDecimal.valueOf(5000)),
            projected2
        );

        assertEquals(p1, p2); // Must be equal despite different scales in Money
    }

    @Test
    public void shareOutDifferentProjectionsNotEqual() {
        UUID memberId = UUID.randomUUID();
        ShareOutProjection p1 = ShareOutProjection.of(
            memberId, "Alice",
            Money.of(BigDecimal.valueOf(50000)),
            Money.of(BigDecimal.valueOf(5000)),
            Money.of(BigDecimal.valueOf(55000))
        );

        ShareOutProjection p2 = ShareOutProjection.of(
            memberId, "Alice",
            Money.of(BigDecimal.valueOf(50000)),
            Money.of(BigDecimal.valueOf(5000)),
            Money.of(BigDecimal.valueOf(50000))
        );

        assertNotEquals(p1, p2);
    }
}
