package com.salon.exception;

import com.salon.dto.response.ErrorResponse;
import jakarta.validation.ConstraintViolationException;
import java.time.DateTimeException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private ResponseEntity<ErrorResponse> error(int status, String code, String message) {
        return ResponseEntity.status(status).body(ErrorResponse.of(code, message));
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(BusinessException exception) {
        return error(exception.getStatus(), exception.getCode(), exception.getMessage());
    }

    @ExceptionHandler({ DataIntegrityViolationException.class, ConcurrencyFailureException.class })
    public ResponseEntity<ErrorResponse> handleDatabaseConflict(Exception exception) {
        return error(
            409,
            exception instanceof DuplicateKeyException ? "DUPLICATE" : "CONFLICT",
            "Conflicting record or concurrent change. Check the record and try again."
        );
    }

    @ExceptionHandler({
        ConstraintViolationException.class,
        MethodArgumentNotValidException.class,
        HandlerMethodValidationException.class,
        HttpMessageNotReadableException.class,
        TypeMismatchException.class,
        DateTimeException.class,
        IllegalArgumentException.class,
    })
    public ResponseEntity<ErrorResponse> handleInvalidRequest() {
        return error(400, "VALIDATION", "Check required fields, dates, numbers and field lengths");
    }

    // The container has already marked the response unusable, e.g. after navigation.
    // Sending another JSON body here would cause a second write failure.
    @ExceptionHandler(org.springframework.web.context.request.async.AsyncRequestNotUsableException.class)
    public void handleClosedResponse() {
        log.warn("Response stream closed before delivery completed");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedFailure(Exception exception) {
        if (exception instanceof org.springframework.web.ErrorResponse httpError) {
            return error(httpError.getStatusCode().value(), "HTTP_ERROR", "Request unavailable");
        }
        log.error("Unhandled request failure: {}", exception.getClass().getName());
        return error(500, "INTERNAL_ERROR", "Unable to complete request");
    }
}
