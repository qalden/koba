package tz.co.kobatrust.loan.api.advice;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import tz.co.kobatrust.loan.domain.exception.InvalidLoanStateException;
import tz.co.kobatrust.loan.domain.exception.LoanNotFoundException;

import java.time.LocalDateTime;

@RestControllerAdvice
public final class GlobalExceptionHandler {

    /**
     * Handles LoanNotFoundException and returns a 404 response.
     *
     * @param ex the exception
     * @param request the web request
     * @return the error response entity
     */
    @ExceptionHandler(LoanNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleLoanNotFound(
            final LoanNotFoundException ex,
            final WebRequest request) {
        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.NOT_FOUND.value(),
                "LoanNotFoundException",
                ex.getMessage(),
                request.getDescription(false).replace("uri=", "")
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    /**
     * Handles InvalidLoanStateException and returns a 409 response.
     *
     * @param ex the exception
     * @param request the web request
     * @return the error response entity
     */
    @ExceptionHandler(InvalidLoanStateException.class)
    public ResponseEntity<ErrorResponse> handleInvalidLoanState(
            final InvalidLoanStateException ex,
            final WebRequest request) {
        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "InvalidLoanStateException",
                ex.getMessage(),
                request.getDescription(false).replace("uri=", "")
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    /**
     * Handles IllegalArgumentException and returns a 400 response.
     *
     * @param ex the exception
     * @param request the web request
     * @return the error response entity
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            final IllegalArgumentException ex,
            final WebRequest request) {
        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                "IllegalArgumentException",
                ex.getMessage(),
                request.getDescription(false).replace("uri=", "")
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Handles IllegalStateException and returns a 409 response.
     *
     * @param ex the exception
     * @param request the web request
     * @return the error response entity
     */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalState(
            final IllegalStateException ex,
            final WebRequest request) {
        ErrorResponse response = new ErrorResponse(
                LocalDateTime.now(),
                HttpStatus.CONFLICT.value(),
                "IllegalStateException",
                ex.getMessage(),
                request.getDescription(false).replace("uri=", "")
        );
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }
}

/**
 * Error response record.
 *
 * @param timestamp the timestamp of the error
 * @param status the HTTP status code
 * @param error the error type
 * @param message the error message
 * @param path the request path
 */
record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path) { }


