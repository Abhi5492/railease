package com.abhishek.railease.common;

import org.springframework.http.HttpStatus;

/** 404 — the thing the client asked for does not exist. */
public class NotFoundException extends ApiException {

    public NotFoundException(String code, String message) {
        super(HttpStatus.NOT_FOUND, code, message);
    }
}
