package com.invex.examen.exception;

import com.invex.examen.constant.ValidationMessages;
import com.invex.examen.dto.ErrorResponse;
import com.invex.examen.dto.ErrorResponse.FieldErrorDetail;
import com.invex.examen.validation.ExpectedValues;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import javax.servlet.http.HttpServletRequest;
import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.lang.NonNull;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Translates exceptions into {@link ErrorResponse} bodies with the right HTTP status.
 */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String PARAMETER_PATH_SEPARATOR = ".";

    private final Clock clock;

    @ExceptionHandler(EmployeeNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(EmployeeNotFoundException ex, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), request.getRequestURI(), List.of());
    }

    @ExceptionHandler(InvalidFieldTypesException.class)
    public ResponseEntity<ErrorResponse> handleInvalidFieldTypes(InvalidFieldTypesException ex,
                                                                 HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ValidationMessages.VALIDATION_FAILED, request.getRequestURI(),
                ex.getFieldErrors());
    }

    @ExceptionHandler(BusinessValidationException.class)
    public ResponseEntity<ErrorResponse> handleBusinessValidation(BusinessValidationException ex,
                                                                  HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request.getRequestURI(), List.of());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex,
                                                                   HttpServletRequest request) {
        List<FieldErrorDetail> fieldErrors = ex.getConstraintViolations().stream()
                .map(violation -> new FieldErrorDetail(fieldName(violation), violation.getMessage()))
                .sorted(Comparator.comparing(FieldErrorDetail::field))
                .collect(Collectors.toList());
        return build(HttpStatus.BAD_REQUEST, ValidationMessages.VALIDATION_FAILED, request.getRequestURI(),
                fieldErrors);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                            HttpServletRequest request) {
        String message = String.format(ValidationMessages.INVALID_PARAMETER, ex.getName(), ex.getValue());
        return build(HttpStatus.BAD_REQUEST, message, request.getRequestURI(), List.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex,
                                                             HttpServletRequest request) {
        log.warn("Data integrity violation on {}: {}", request.getRequestURI(),
                ex.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT, ValidationMessages.DATA_CONFLICT, request.getRequestURI(), List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error on {}", request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, ValidationMessages.UNEXPECTED_ERROR,
                request.getRequestURI(), List.of());
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(@NonNull MethodArgumentNotValidException ex,
                                                                  @NonNull HttpHeaders headers,
                                                                  @NonNull HttpStatus status,
                                                                  @NonNull WebRequest request) {
        return validationFailed(ex, request);
    }

    @Override
    protected ResponseEntity<Object> handleBindException(@NonNull BindException ex,
                                                         @NonNull HttpHeaders headers,
                                                         @NonNull HttpStatus status,
                                                         @NonNull WebRequest request) {
        return validationFailed(ex, request);
    }

    private ResponseEntity<Object> validationFailed(BindException ex, WebRequest request) {
        List<FieldErrorDetail> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldErrorDetail(error.getField(), error.getDefaultMessage()))
                .sorted(Comparator.comparing(FieldErrorDetail::field))
                .collect(Collectors.toList());
        return asObject(build(HttpStatus.BAD_REQUEST, ValidationMessages.VALIDATION_FAILED, path(request),
                fieldErrors));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(@NonNull HttpMessageNotReadableException ex,
                                                                  @NonNull HttpHeaders headers,
                                                                  @NonNull HttpStatus status,
                                                                  @NonNull WebRequest request) {
        log.debug("Unreadable request body: {}", ex.getMessage());
        List<FieldErrorDetail> fieldErrors = fieldErrors(ex);
        String message = fieldErrors.isEmpty() ? ValidationMessages.MALFORMED_REQUEST : ValidationMessages.VALIDATION_FAILED;
        return asObject(build(HttpStatus.BAD_REQUEST, message, path(request), fieldErrors));
    }

    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(
            @NonNull MissingServletRequestParameterException ex,
            @NonNull HttpHeaders headers,
            @NonNull HttpStatus status,
            @NonNull WebRequest request) {
        String message = String.format(ValidationMessages.MISSING_PARAMETER, ex.getParameterName());
        return asObject(build(HttpStatus.BAD_REQUEST, message, path(request), List.of()));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(@NonNull Exception ex, Object body,
                                                             @NonNull HttpHeaders headers,
                                                             @NonNull HttpStatus status,
                                                             @NonNull WebRequest request) {
        ErrorResponse error = errorBody(status, status.getReasonPhrase(), path(request), List.of());
        return ResponseEntity.status(status).headers(headers).body(error);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message, String path,
                                                List<FieldErrorDetail> fieldErrors) {
        return ResponseEntity.status(status).body(errorBody(status, message, path, fieldErrors));
    }

    private ErrorResponse errorBody(HttpStatus status, String message, String path,
                                    List<FieldErrorDetail> fieldErrors) {
        return ErrorResponse.builder()
                .timestamp(LocalDateTime.now(clock))
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(path)
                .fieldErrors(fieldErrors)
                .build();
    }

    private static ResponseEntity<Object> asObject(ResponseEntity<ErrorResponse> response) {
        return ResponseEntity.status(response.getStatusCode()).body(response.getBody());
    }

    private static List<FieldErrorDetail> fieldErrors(HttpMessageNotReadableException ex) {
        if (!(ex.getCause() instanceof MismatchedInputException mismatch) || mismatch.getPath().isEmpty()) {
            return List.of();
        }
        StringBuilder field = new StringBuilder();
        for (JsonMappingException.Reference reference : mismatch.getPath()) {
            if (reference.getFieldName() != null) {
                field.append(field.length() == 0 ? "" : ".").append(reference.getFieldName());
            } else {
                field.append("[").append(reference.getIndex()).append("]");
            }
        }
        return List.of(new FieldErrorDetail(field.toString(), ExpectedValues.describe(mismatch.getTargetType())));
    }


    private static String path(WebRequest request) {
        return ((ServletWebRequest) request).getRequest().getRequestURI();
    }

    /**
     * Turns a method validation path such as {@code create.requests[0].firstName}
     * into {@code requests[0].firstName}.
     */
    private static String fieldName(ConstraintViolation<?> violation) {
        String propertyPath = violation.getPropertyPath().toString();
        int separator = propertyPath.indexOf(PARAMETER_PATH_SEPARATOR);
        return separator < 0 ? propertyPath : propertyPath.substring(separator + 1);
    }
}
