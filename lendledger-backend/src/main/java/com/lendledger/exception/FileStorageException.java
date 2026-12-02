package com.lendledger.exception;

import org.springframework.http.HttpStatus;

/**
 * Problems with uploaded photos: wrong file type (400) or disk errors (500).
 */
public class FileStorageException extends ApiException {

    public FileStorageException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }

    public FileStorageException(String message, Throwable cause) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, message);
        initCause(cause);
    }
}
