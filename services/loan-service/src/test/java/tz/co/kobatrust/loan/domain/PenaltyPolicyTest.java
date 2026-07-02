package tz.co.kobatrust.loan.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import tz.co.kobatrust.loan.domain.value.Money;
import tz.co.kobatrust.loan.domain.value.PenaltyPolicy;

public class PenaltyPolicyTest {

    @Test
    public void createPenaltyPolicyWithValidParameters() {
        Money flatFee = Money.of(BigDecimal.valueOf(5_000));
        BigDecimal percentage = BigDecimal.valueOf(2.0);

        PenaltyPolicy policy = new PenaltyPolicy(flatFee, percentage);

        assertEquals(flatFee, policy.getFlatFeeAmount());
        assertEquals(percentage, policy.getPercentageOfPrincipal());
    }

    @Test
    public void calculatePenaltyReturnsZeroForNegativeDaysOverdue() {
        PenaltyPolicy policy = new PenaltyPolicy(
            Money.of(BigDecimal.valueOf(5_000)),
            BigDecimal.valueOf(2.0)
        );

        Money penalty = policy.calculatePenalty(
            Money.of(BigDecimal.valueOf(500_000)),
            -5,
            30
        );

        assertTrue(penalty.isZero());
    }

    @Test
    public void calculatePenaltyForFirstCycleOverdue() {
        PenaltyPolicy policy = new PenaltyPolicy(
            Money.of(BigDecimal.valueOf(5_000)),
            BigDecimal.valueOf(2.0)
        );
        Money principal = Money.of(BigDecimal.valueOf(500_000));

        Money penalty = policy.calculatePenalty(principal, 5, 30);

        Money expectedPercentage = principal.multiply(BigDecimal.valueOf(0.02));
        Money expectedTotal = Money.of(BigDecimal.valueOf(5_000)).add(expectedPercentage);
        assertEquals(expectedTotal, penalty);
    }

    @Test
    public void calculatePenaltyForMultipleCyclesOverdue() {
        PenaltyPolicy policy = new PenaltyPolicy(
            Money.of(BigDecimal.valueOf(5_000)),
            BigDecimal.valueOf(2.0)
        );
        Money principal = Money.of(BigDecimal.valueOf(500_000));

        Money penalty = policy.calculatePenalty(principal, 65, 30);

        Money percentagePenalty = principal.multiply(BigDecimal.valueOf(0.02));
        Money penaltyPerCycle = Money.of(BigDecimal.valueOf(5_000)).add(percentagePenalty);
        Money expectedTotal = penaltyPerCycle.multiply(BigDecimal.valueOf(3));
        assertEquals(expectedTotal, penalty);
    }

    @Test
    public void penaltyPolicyRejectsNullFlatFee() {
        assertThrows(
            NullPointerException.class,
            () -> new PenaltyPolicy(null, BigDecimal.valueOf(2.0))
        );
    }

    @Test
    public void penaltyPolicyRejectsNullPercentage() {
        assertThrows(
            NullPointerException.class,
            () -> new PenaltyPolicy(Money.of(BigDecimal.valueOf(5_000)), null)
        );
    }

    @Test
    public void penaltyPolicyRejectsNegativePercentage() {
        assertThrows(
            IllegalArgumentException.class,
            () -> new PenaltyPolicy(Money.of(BigDecimal.valueOf(5_000)), BigDecimal.valueOf(-2.0))
        );
    }

    @Test
    public void penaltyPolicyAcceptsZeroPercentage() {
        PenaltyPolicy policy = new PenaltyPolicy(
            Money.of(BigDecimal.valueOf(5_000)),
            BigDecimal.ZERO
        );

        Money penalty = policy.calculatePenalty(
            Money.of(BigDecimal.valueOf(500_000)),
            5,
            30
        );

        assertEquals(Money.of(BigDecimal.valueOf(5_000)), penalty);
    }

    @Test
    public void penaltyPolicyWithZeroFlatFee() {
        PenaltyPolicy policy = new PenaltyPolicy(
            Money.of(BigDecimal.ZERO),
            BigDecimal.valueOf(2.0)
        );

        Money penalty = policy.calculatePenalty(
            Money.of(BigDecimal.valueOf(500_000)),
            5,
            30
        );

        Money expectedPercentage = Money.of(BigDecimal.valueOf(500_000)).multiply(BigDecimal.valueOf(0.02));
        assertEquals(expectedPercentage, penalty);
    }
}
