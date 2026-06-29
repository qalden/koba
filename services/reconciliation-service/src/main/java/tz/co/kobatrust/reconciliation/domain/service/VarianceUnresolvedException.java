package tz.co.kobatrust.reconciliation.domain.service;

/**
 * Thrown when a reconciliation operation is blocked by unresolved variance.
 *
 * INVARIANT: Any group operation (disbursement, loan creation, etc.) must be blocked
 * while variance is PENDING, to ensure zero-variance reconciliation.
 *
 * Recovery: Variance must be manually resolved via ReconciliationCycle.resolveVariance()
 * or approved via ReconciliationCycle.approveWithOverride() before retry.
 */
public class VarianceUnresolvedException extends RuntimeException {
    public VarianceUnresolvedException(String message) {
        super(message);
    }

    public VarianceUnresolvedException(String message, Throwable cause) {
        super(message, cause);
    }
}
