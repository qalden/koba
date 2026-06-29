package tz.co.kobatrust.reconciliation.api.advice;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tz.co.kobatrust.reconciliation.domain.service.NegativePoolException;
import tz.co.kobatrust.reconciliation.domain.service.VarianceUnresolvedException;

@RestControllerAdvice
public class ReconciliationExceptionHandler {

    @ExceptionHandler(VarianceUnresolvedException.class)
    public ResponseEntity<ErrorResponse> handleVarianceUnresolved(VarianceUnresolvedException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(new ErrorResponse(
                "VARIANCE_UNRESOLVED",
                ex.getMessage()
            ));
    }

    @ExceptionHandler(NegativePoolException.class)
    public ResponseEntity<ErrorResponse> handleNegativePool(NegativePoolException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(new ErrorResponse(
                "NEGATIVE_POOL_NOT_ALLOWED",
                ex.getMessage()
            ));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(new ErrorResponse(
                "INVALID_REQUEST",
                ex.getMessage()
            ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(new ErrorResponse(
                "INTERNAL_SERVER_ERROR",
                ex.getMessage()
            ));
    }

    public record ErrorResponse(String code, String message) {}
}
