package tz.co.kobatrust.loan.domain.exception;

/**
 * Exception thrown when a loan is in an invalid state for an operation.
 */
public final class InvalidLoanStateException extends RuntimeException {

    /**
     * Constructs a new InvalidLoanStateException with the specified message.
     *
     * @param message the detail message
     */
    public InvalidLoanStateException(final String message) {
        super(message);
    }

    /**
     * Constructs a new InvalidLoanStateException with message and cause.
     *
     * @param message the detail message
     * @param cause the cause
     */
    public InvalidLoanStateException(
            final String message,
            final Throwable cause) {
        super(message, cause);
    }
}

