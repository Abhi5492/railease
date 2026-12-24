package com.abhishek.railease.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * @RestControllerAdvice = one place to translate exceptions thrown ANYWHERE in
 * the app into clean HTTP responses. Every response here uses the same ApiError shape.
 *
 * Order of thinking, from most to least specific:
 *   1. Our own ApiException subclasses  → their own status + code
 *   2. Spring's input errors            → 400
 *   3. DB constraint violations         → 409 (the DB caught a duplicate our code missed)
 *   4. Anything else                    → 500, logged, with NO internal details leaked
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** One handler for all our exceptions: the exception itself knows its status and code. */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> handleApi(ApiException ex) {
        return ResponseEntity.status(ex.getStatus()).body(ApiError.of(ex.getCode(), ex.getMessage()));
    }

    /**
     * Thrown when a @Valid request DTO breaks a rule (@NotBlank, @Size, ...).
     * Returns every failed field, e.g. "coaches[0].seats[0].seatNumber": "must not be blank".
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> fields.putIfAbsent(e.getField(), e.getDefaultMessage()));
        return ApiError.withFields("VALIDATION_FAILED", "Request has invalid fields", fields);
    }

    /**
     * Thrown by Jackson BEFORE validation runs: broken JSON, or a value that can't
     * be converted, like "classType": "SLEEPR" (not a ClassType constant).
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleUnreadable(HttpMessageNotReadableException ex) {
        return ApiError.of("MALFORMED_REQUEST",
                "Malformed JSON or invalid value (check enum fields like classType, berthType)");
    }

    /** e.g. GET /api/admin/trains/abc — "abc" is not a Long. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return ApiError.of("INVALID_PARAMETER", "Invalid value for '" + ex.getName() + "'");
    }

    /** Unknown URL. */
    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError handleNoResource(NoResourceFoundException ex) {
        return ApiError.of("NOT_FOUND", "No endpoint " + ex.getResourcePath());
    }

    /**
     * A UNIQUE or FK constraint in Postgres rejected the write. This is the safety net:
     * e.g. two requests create train "12951" at the same instant — both pass the
     * existsByNumber() check, but the DB's UNIQUE constraint lets only one insert win.
     * (Exactly the pattern that will prevent double booking in M4.)
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiError handleConstraint(DataIntegrityViolationException ex) {
        log.warn("Constraint violation: {}", ex.getMostSpecificCause().getMessage());
        return ApiError.of("CONSTRAINT_VIOLATION", "The request conflicts with existing data");
    }

    /** Last resort. Log the full stack trace for us; tell the client nothing internal. */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiError handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return ApiError.of("INTERNAL_ERROR", "Something went wrong");
    }
}
