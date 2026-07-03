package tz.co.kobatrust.reconciliation.domain.event;

import java.math.BigDecimal;
import java.util.UUID;

/** Event emitted when external balance is synced and variance is computed. */
public final class VarianceSynced extends DomainEvent {
    private final UUID groupId;
    private final BigDecimal variance;
    private final BigDecimal externalBalance;
    private final BigDecimal bookBalance;

    /**
     * Constructs a VarianceSynced event.
     *
     * @param aggregateId the reconciliation cycle ID
     * @param groupIdParam the group ID
     * @param varianceParam the computed variance
     * @param externalBalanceParam the external balance
     * @param bookBalanceParam the book balance
     */
    public VarianceSynced(
        final UUID aggregateId,
        final UUID groupIdParam,
        final BigDecimal varianceParam,
        final BigDecimal externalBalanceParam,
        final BigDecimal bookBalanceParam
    ) {
        super(aggregateId, "ReconciliationCycle");
        this.groupId = groupIdParam;
        this.variance = varianceParam;
        this.externalBalance = externalBalanceParam;
        this.bookBalance = bookBalanceParam;
    }

    /**
     * Gets the group ID.
     *
     * @return the group ID
     */
    public UUID getGroupId() {
        return groupId;
    }

    /**
     * Gets the computed variance.
     *
     * @return the variance
     */
    public BigDecimal getVariance() {
        return variance;
    }

    /**
     * Gets the external balance.
     *
     * @return the external balance
     */
    public BigDecimal getExternalBalance() {
        return externalBalance;
    }

    /**
     * Gets the book balance.
     *
     * @return the book balance
     */
    public BigDecimal getBookBalance() {
        return bookBalance;
    }
}
