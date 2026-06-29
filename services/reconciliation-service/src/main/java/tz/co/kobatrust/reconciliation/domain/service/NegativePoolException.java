package tz.co.kobatrust.reconciliation.domain.service;

/**
 * Thrown when a disbursement would result in negative group pool balance with no valid override.
 *
 * INVARIANT: Pool balance must never go negative unless covered by an approved,
 * non-expired ApprovedOverride with sufficient amount.
 *
 * Recovery: Either:
 * 1. Reduce disbursement amount, OR
 * 2. Increase group pool balance via contributions, OR
 * 3. Request and obtain an ApprovedOverride for the shortfall
 */
public class NegativePoolException extends RuntimeException {
    public NegativePoolException(String message) {
        super(message);
    }

    public NegativePoolException(String message, Throwable cause) {
        super(message, cause);
    }
}
