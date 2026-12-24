package com.abhishek.railease.common;

import org.springframework.http.HttpStatus;

/**
 * 409 — the request is valid, but clashes with the current state of the data
 * (e.g. a train with this number already exists, or later: this seat is already taken).
 */
public class ConflictException extends ApiException {

    public ConflictException(String code, String message) {
        super(HttpStatus.CONFLICT, code, message);
    }
}
