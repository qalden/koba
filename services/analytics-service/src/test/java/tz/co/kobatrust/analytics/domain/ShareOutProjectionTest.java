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
}
