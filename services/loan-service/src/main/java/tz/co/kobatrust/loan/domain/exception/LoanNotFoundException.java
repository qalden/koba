package tz.co.kobatrust.loan.domain.exception;

/**
 * Exception thrown when a loan is not found.
 */
public final class LoanNotFoundException extends RuntimeException {

    /**
     * Constructs a new LoanNotFoundException with the specified message.
     *
     * @param message the detail message
     */
    public LoanNotFoundException(final String message) {
        super(message);
    }

    /**
     * Constructs a new LoanNotFoundException with message and cause.
     *
     * @param message the detail message
     * @param cause the cause
     */
    public LoanNotFoundException(final String message, final Throwable cause) {
        super(message, cause);
    }
}

