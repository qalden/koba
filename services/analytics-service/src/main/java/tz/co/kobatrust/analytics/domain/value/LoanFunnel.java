package tz.co.kobatrust.analytics.domain.value;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public final class LoanFunnel {
    private final int requestedCount;
    private final int approvedCount;
    private final int disbursedCount;
    private final LocalDateTime asOf;

    private LoanFunnel(int requestedCount, int approvedCount, int disbursedCount, LocalDateTime asOf) {
        if (requestedCount < 0 || approvedCount < 0 || disbursedCount < 0) {
            throw new IllegalArgumentException("Counts cannot be negative");
        }
        if (approvedCount > requestedCount) {
            throw new IllegalArgumentException("Approved count cannot exceed requested count");
        }
        if (disbursedCount > approvedCount) {
            throw new IllegalArgumentException("Disbursed count cannot exceed approved count");
        }
        if (asOf == null) {
            throw new IllegalArgumentException("asOf date cannot be null");
        }
        this.requestedCount = requestedCount;
        this.approvedCount = approvedCount;
        this.disbursedCount = disbursedCount;
        this.asOf = asOf;
    }

    public static LoanFunnel of(int requestedCount, int approvedCount, int disbursedCount, LocalDateTime asOf) {
        return new LoanFunnel(requestedCount, approvedCount, disbursedCount, asOf);
    }

    public int getRequestedCount() {
        return requestedCount;
    }

    public int getApprovedCount() {
        return approvedCount;
    }

    public int getDisbursedCount() {
        return disbursedCount;
    }

    public LocalDateTime getAsOf() {
        return asOf;
    }

    public BigDecimal getApprovalRate() {
        if (requestedCount == 0) return BigDecimal.ZERO;
        return BigDecimal.valueOf(approvedCount)
            .divide(BigDecimal.valueOf(requestedCount), 4, java.math.RoundingMode.HALF_UP);
    }

    public BigDecimal getDisbursementRate() {
        if (approvedCount == 0) return BigDecimal.ZERO;
        return BigDecimal.valueOf(disbursedCount)
            .divide(BigDecimal.valueOf(approvedCount), 4, java.math.RoundingMode.HALF_UP);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LoanFunnel that = (LoanFunnel) o;
        return requestedCount == that.requestedCount && approvedCount == that.approvedCount &&
               disbursedCount == that.disbursedCount && Objects.equals(asOf, that.asOf);
    }

    @Override
    public int hashCode() {
        return Objects.hash(requestedCount, approvedCount, disbursedCount, asOf);
    }
}
