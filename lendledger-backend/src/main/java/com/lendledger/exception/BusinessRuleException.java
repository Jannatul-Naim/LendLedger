package com.lendledger.exception;

import org.springframework.http.HttpStatus;

/**
 * 400 - the request is well-formed but breaks a business rule,
 * e.g. "due date is before the transaction date" or "current password is wrong".
 */
public class BusinessRuleException extends ApiException {

    public BusinessRuleException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }

    protected BusinessRuleException(HttpStatus status, String message) {
        super(status, message);
    }
}
