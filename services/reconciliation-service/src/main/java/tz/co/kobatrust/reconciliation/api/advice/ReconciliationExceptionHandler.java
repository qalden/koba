package tz.co.kobatrust.reconciliation.api.advice;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tz.co.kobatrust.reconciliation.domain.service.NegativePoolException;
import tz.co.kobatrust.reconciliation.domain.service.VarianceUnresolvedException;

/**
 * Global exception handler for reconciliation endpoints.
 * Maps domain exceptions to appropriate HTTP status codes and error responses.
 */
@RestControllerAdvice
public final class ReconciliationExceptionHandler {

    /**
     * Handles VarianceUnresolvedException by returning 409 CONFLICT.
     *
     * @param ex the variance unresolved exception
     * @return a response entity with conflict status
     */
    @ExceptionHandler(VarianceUnresolvedException.class)
    public ResponseEntity<ErrorResponse> handleVarianceUnresolved(
            final VarianceUnresolvedException ex
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(new ErrorResponse(
                "VARIANCE_UNRESOLVED",
                ex.getMessage()
            ));
    }

    /**
     * Handles NegativePoolException by returning 409 CONFLICT.
     *
     * @param ex the negative pool exception
     * @return a response entity with conflict status
     */
    @ExceptionHandler(NegativePoolException.class)
    public ResponseEntity<ErrorResponse> handleNegativePool(
            final NegativePoolException ex
    ) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(new ErrorResponse(
                "NEGATIVE_POOL_NOT_ALLOWED",
                ex.getMessage()
            ));
    }

    /**
     * Handles IllegalArgumentException by returning 400 BAD_REQUEST.
     *
     * @param ex the illegal argument exception
     * @return a response entity with bad request status
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            final IllegalArgumentException ex
    ) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(new ErrorResponse(
                "INVALID_REQUEST",
                ex.getMessage()
            ));
    }

    /**
     * Handles generic Exception by returning 500 INTERNAL_SERVER_ERROR.
     *
     * @param ex the generic exception
     * @return a response entity with internal server error status
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(
            final Exception ex
    ) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(new ErrorResponse(
                "INTERNAL_SERVER_ERROR",
                ex.getMessage()
            ));
    }

    /**
     * Error response record containing error code and message.
     *
     * @param code the error code
     * @param message the error message
     */
    public record ErrorResponse(String code, String message) { }
}
