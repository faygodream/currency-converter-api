package com.example.currencyconverter.exception;

import com.example.currencyconverter.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * Turns every exception thrown by the API into a uniform JSON payload.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** Bean validation of {@code @Valid} query parameters (records bound from the query string). */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<ErrorResponse> handleBindException(BindException e, HttpServletRequest request) {
        List<ErrorResponse.ValidationError> details = e.getBindingResult().getFieldErrors().stream()
                .map(this::toValidationError)
                .sorted(Comparator.comparing(ErrorResponse.ValidationError::field))
                .toList();

        return build(HttpStatus.BAD_REQUEST, "Request parameters are invalid", request, details);
    }

    /** Bean validation of parameters annotated directly on the controller method. */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException e,
                                                                  HttpServletRequest request) {
        List<ErrorResponse.ValidationError> details = e.getConstraintViolations().stream()
                .map(violation -> new ErrorResponse.ValidationError(
                        lastPathNode(violation.getPropertyPath().toString()),
                        violation.getInvalidValue(),
                        violation.getMessage()))
                .sorted(Comparator.comparing(ErrorResponse.ValidationError::field))
                .toList();

        return build(HttpStatus.BAD_REQUEST, "Request parameters are invalid", request, details);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException e,
                                                               HttpServletRequest request) {
        List<ErrorResponse.ValidationError> details = List.of(
                new ErrorResponse.ValidationError(e.getParameterName(), null, "is required"));
        return build(HttpStatus.BAD_REQUEST, "Required request parameter is missing", request, details);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException e,
                                                            HttpServletRequest request) {
        List<ErrorResponse.ValidationError> details = List.of(
                new ErrorResponse.ValidationError(e.getName(), e.getValue(), "has an invalid format"));
        return build(HttpStatus.BAD_REQUEST, "Request parameters are invalid", request, details);
    }

    @ExceptionHandler(CurrencyNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleCurrencyNotSupported(CurrencyNotSupportedException e,
                                                                    HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, e.getMessage(), request, List.of());
    }

    @ExceptionHandler(ExternalApiException.class)
    public ResponseEntity<ErrorResponse> handleExternalApi(ExternalApiException e, HttpServletRequest request) {
        log.error("External exchange rates provider failed", e);
        return build(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage(), request, List.of());
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(NoHandlerFoundException e, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, "No endpoint " + e.getRequestURL(), request, List.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException e, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, "No endpoint /" + e.getResourcePath(), request, List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception e, HttpServletRequest request) {
        log.error("Unexpected error while handling {} {}", request.getMethod(), request.getRequestURI(), e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected internal error", request, List.of());
    }

    private ErrorResponse.ValidationError toValidationError(FieldError fieldError) {
        // type conversion failures carry a Java-flavoured message, replace it with something readable
        boolean typeMismatch = "typeMismatch".equals(fieldError.getCode());
        return new ErrorResponse.ValidationError(
                fieldError.getField(),
                fieldError.getRejectedValue(),
                typeMismatch ? "has an invalid format" : fieldError.getDefaultMessage());
    }

    private String lastPathNode(String propertyPath) {
        int lastDot = propertyPath.lastIndexOf('.');
        return lastDot < 0 ? propertyPath : propertyPath.substring(lastDot + 1);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status,
                                                String message,
                                                HttpServletRequest request,
                                                List<ErrorResponse.ValidationError> details) {
        ErrorResponse body = new ErrorResponse(
                OffsetDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI(),
                details);
        return ResponseEntity.status(status).body(body);
    }
}
