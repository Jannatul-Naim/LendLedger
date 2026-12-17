package com.lendledger.exception;

import org.springframework.http.HttpStatus;

/**
 * 503 - a helper service we depend on (the Python statistics service) is not
 * reachable or answered with an error. The rest of the app keeps working.
 */
public class ExternalServiceException extends ApiException {

    public ExternalServiceException(String message) {
        super(HttpStatus.SERVICE_UNAVAILABLE, message);
    }
}
