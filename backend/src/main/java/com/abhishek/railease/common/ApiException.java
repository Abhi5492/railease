package com.abhishek.railease.common;

import org.springframework.http.HttpStatus;

/**
 * Base class for every error WE throw on purpose. It carries the HTTP status and a
 * stable machine-readable code (e.g. "TRAIN_NOT_FOUND") that the frontend can switch on.
 *
 * WHY our own exceptions instead of IllegalArgumentException / NoSuchElementException?
 * Those JDK exceptions can also be thrown by bugs deep inside libraries. If we mapped
 * them to 400/404, a real bug would be disguised as "bad input". Our own types mean:
 * only code that MEANS "not found" produces a 404. Everything unexpected becomes a 500.
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    protected ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
