package com.abhishek.railease.common;

import org.springframework.http.HttpStatus;

/**
 * 400 — the input is well-formed JSON and passes @Valid, but breaks a business rule
 * that annotations can't express (e.g. route distances must increase stop by stop).
 */
public class BadRequestException extends ApiException {

    public BadRequestException(String code, String message) {
        super(HttpStatus.BAD_REQUEST, code, message);
    }
}
