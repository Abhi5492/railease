package com.abhishek.railease.common;

import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * @RestControllerAdvice = one place to translate exceptions thrown ANYWHERE in
 * the app into clean HTTP responses. Without this, an uncaught exception becomes
 * a generic 500. With it, we map specific exceptions to meaningful status codes.
 *
 * (This is the humble beginning of the "error envelope" idea from the LLD.)
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST) // 400
    public Map<String, String> handleBadRequest(IllegalArgumentException ex) {
        return Map.of("error", ex.getMessage());
    }

    /**
     * Thrown when a @Valid request DTO breaks a rule (@NotBlank, @Size, ...).
     * Returns every failed field, e.g. {"name": "must not be blank",
     * "coaches[0].seats[0].seatNumber": "must not be blank"}.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST) // 400
    public Map<String, String> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> errors.putIfAbsent(e.getField(), e.getDefaultMessage()));
        return errors;
    }

    /**
     * Thrown by Jackson BEFORE validation runs: broken JSON, or a value that can't
     * be converted, like "classType": "SLEEPR" (not a ClassType constant).
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST) // 400
    public Map<String, String> handleUnreadable(HttpMessageNotReadableException ex) {
        return Map.of("error", "Malformed JSON or invalid value (check enum fields like classType, berthType)");
    }

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND) // 404
    public Map<String, String> handleNotFound(NoSuchElementException ex) {
        return Map.of("error", ex.getMessage());
    }
}
