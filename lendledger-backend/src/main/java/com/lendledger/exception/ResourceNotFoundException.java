package com.lendledger.exception;

import org.springframework.http.HttpStatus;

/**
 * 404 - the requested thing does not exist OR it belongs to another user.
 * (We deliberately do not tell a user that someone else's record exists.)
 */
public class ResourceNotFoundException extends ApiException {

    public ResourceNotFoundException(String resource, Object id) {
        super(HttpStatus.NOT_FOUND, resource + " with id " + id + " was not found");
    }

    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
