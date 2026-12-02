package com.lendledger.exception;

import org.springframework.http.HttpStatus;

/**
 * Parent of all our own exceptions. Each child decides which HTTP status it maps to,
 * so the GlobalExceptionHandler needs only ONE method for all of them (polymorphism).
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
