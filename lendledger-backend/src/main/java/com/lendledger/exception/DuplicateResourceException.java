package com.lendledger.exception;

import org.springframework.http.HttpStatus;

/**
 * 409 - something with the same unique value already exists (e.g. email already registered).
 */
public class DuplicateResourceException extends ApiException {

    public DuplicateResourceException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
