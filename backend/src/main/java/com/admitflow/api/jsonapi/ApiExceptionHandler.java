package com.admitflow.api.jsonapi;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Turns every error raised in a controller into a JSON:API error document (api-conventions §5). */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<JsonApi.Errors> api(ApiException e) {
        return respond(e.status(), new JsonApi.Error(CorrelationIdFilter.current(), String.valueOf(e.status().value()),
                e.code(), e.title(), e.getMessage(), e.source()));
    }

    /** One error per invalid field, each pointing at it. The rejected value is never echoed. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<JsonApi.Errors> invalid(MethodArgumentNotValidException e) {
        List<JsonApi.Error> errors = e.getBindingResult().getFieldErrors().stream()
                .map(f -> error(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_FAILED", "Invalid attribute",
                        f.getDefaultMessage(),
                        "/" + f.getField().replace('.', '/').replace('[', '/').replace("]", "")))
                .toList();
        return ResponseEntity.unprocessableEntity().contentType(JsonApi.MEDIA).body(new JsonApi.Errors(errors));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<JsonApi.Errors> unreadable(HttpMessageNotReadableException e) {
        return respond(HttpStatus.BAD_REQUEST, error(HttpStatus.BAD_REQUEST, "MALFORMED_DOCUMENT",
                "Malformed document", "The request body is not a valid JSON:API document.", null));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<JsonApi.Errors> unsupportedType(HttpMediaTypeNotSupportedException e) {
        return respond(HttpStatus.UNSUPPORTED_MEDIA_TYPE, error(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "UNSUPPORTED_MEDIA_TYPE", "Unsupported media type",
                "Send application/vnd.api+json (or application/json).", null));
    }

    /** The caller accepts nothing we can send, so there is no body we could write. */
    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    ResponseEntity<Void> notAcceptable(HttpMediaTypeNotAcceptableException e) {
        return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE).build();
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<JsonApi.Errors> wrongMethod(HttpRequestMethodNotSupportedException e) {
        return respond(HttpStatus.METHOD_NOT_ALLOWED, error(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED",
                "Method not allowed", null, null));
    }

    /** An unknown path answers exactly like an unknown record. */
    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<JsonApi.Errors> notFound(NoResourceFoundException e) {
        return api(new NotFoundException());
    }

    /** An id in the path that isn't a UUID can't name any record. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<JsonApi.Errors> malformedId(MethodArgumentTypeMismatchException e) {
        return api(new NotFoundException());
    }

    /** Anything unexpected: log it with the request ID, tell the caller nothing about the cause. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<JsonApi.Errors> unexpected(Exception e) {
        log.error("Unexpected error", e);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Internal error", null, null));
    }

    public static JsonApi.Error error(HttpStatus status, String code, String title, String detail, String pointer) {
        return new JsonApi.Error(CorrelationIdFilter.current(), String.valueOf(status.value()), code, title, detail,
                pointer == null ? null : Map.of("pointer", pointer));
    }

    private static ResponseEntity<JsonApi.Errors> respond(HttpStatus status, JsonApi.Error error) {
        return ResponseEntity.status(status).contentType(JsonApi.MEDIA).body(new JsonApi.Errors(List.of(error)));
    }
}
