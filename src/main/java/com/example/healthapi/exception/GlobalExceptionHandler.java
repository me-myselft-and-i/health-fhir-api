package com.example.healthapi.exception;

import ca.uhn.fhir.context.FhirContext;
import jakarta.validation.ConstraintViolationException;
import org.hl7.fhir.r4.model.OperationOutcome;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Renders every error as a FHIR OperationOutcome.
 * Extends ResponseEntityExceptionHandler so Spring MVC's own exceptions
 * (missing parameter, bad type, 404 path, 405 method, ...) keep their 4xx status.
 */
@ControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final MediaType FHIR_JSON = MediaType.valueOf("application/fhir+json");
    private static final HttpStatus UNPROCESSABLE = HttpStatus.UNPROCESSABLE_ENTITY;

    private final FhirContext fhirContext;

    public GlobalExceptionHandler(FhirContext fhirContext) {
        this.fhirContext = fhirContext;
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<Object> handleBadRequest(BadRequestException ex) {
        return outcome(UNPROCESSABLE, OperationOutcome.IssueType.INVALID, ex.getMessage());
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<Object> handleNotFound(NotFoundException ex) {
        return outcome(HttpStatus.NOT_FOUND, OperationOutcome.IssueType.NOTFOUND, ex.getMessage());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Object> handleConstraintViolation(ConstraintViolationException ex) {
        String msg = ex.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.joining("; "));
        return outcome(UNPROCESSABLE, OperationOutcome.IssueType.INVALID, "Validation error: " + msg);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String msg = ex.getAllValidationResults().stream()
                .map(r -> r.getMethodParameter().getParameterName() + ": " + r.getResolvableErrors().stream()
                        .map(MessageSourceResolvable::getDefaultMessage)
                        .collect(Collectors.joining(", ")))
                .collect(Collectors.joining("; "));
        return outcome(UNPROCESSABLE, OperationOutcome.IssueType.INVALID, "Validation error: " + msg);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String msg = ex.getBindingResult().getAllErrors().stream()
                .map(MessageSourceResolvable::getDefaultMessage)
                .collect(Collectors.joining("; "));
        return outcome(UNPROCESSABLE, OperationOutcome.IssueType.INVALID, "Validation error: " + msg);
    }

    /** All other Spring MVC exceptions: keep their status, render as OperationOutcome. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String detail = (body instanceof ProblemDetail pd && pd.getDetail() != null) ? pd.getDetail() : ex.getMessage();
        OperationOutcome.IssueType type = switch (status.value()) {
            case 404 -> OperationOutcome.IssueType.NOTFOUND;
            case 405, 406, 415 -> OperationOutcome.IssueType.NOTSUPPORTED;
            default -> status.is4xxClientError() ? OperationOutcome.IssueType.INVALID : OperationOutcome.IssueType.EXCEPTION;
        };
        if (status.is5xxServerError()) {
            return serverError(ex);
        }
        return outcome(status, type, detail);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleGeneric(Exception ex) {
        return serverError(ex);
    }

    private ResponseEntity<Object> serverError(Exception ex) {
        String correlationId = UUID.randomUUID().toString();
        log.error("Unhandled error, correlationId={}", correlationId, ex);
        return outcome(HttpStatus.INTERNAL_SERVER_ERROR, OperationOutcome.IssueType.EXCEPTION,
                "Internal error. Correlation ID: " + correlationId);
    }

    private ResponseEntity<Object> outcome(HttpStatusCode status, OperationOutcome.IssueType type, String diagnostics) {
        OperationOutcome oo = new OperationOutcome();
        oo.addIssue()
                .setSeverity(OperationOutcome.IssueSeverity.ERROR)
                .setCode(type)
                .setDiagnostics(diagnostics);
        String json = fhirContext.newJsonParser().setPrettyPrint(true).encodeResourceToString(oo);
        return ResponseEntity.status(status).contentType(FHIR_JSON).body(json);
    }
}
