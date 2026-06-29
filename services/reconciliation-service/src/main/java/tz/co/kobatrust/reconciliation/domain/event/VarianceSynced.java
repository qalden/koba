package tz.co.kobatrust.reconciliation.domain.event;

import java.math.BigDecimal;
import java.util.UUID;

public class VarianceSynced extends DomainEvent {
    private final UUID groupId;
    private final BigDecimal variance;
    private final BigDecimal externalBalance;
    private final BigDecimal bookBalance;

    public VarianceSynced(UUID aggregateId, UUID groupId, BigDecimal variance, BigDecimal externalBalance, BigDecimal bookBalance) {
        super(aggregateId, "ReconciliationCycle");
        this.groupId = groupId;
        this.variance = variance;
        this.externalBalance = externalBalance;
        this.bookBalance = bookBalance;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public BigDecimal getVariance() {
        return variance;
    }

    public BigDecimal getExternalBalance() {
        return externalBalance;
    }

    public BigDecimal getBookBalance() {
        return bookBalance;
    }
}
