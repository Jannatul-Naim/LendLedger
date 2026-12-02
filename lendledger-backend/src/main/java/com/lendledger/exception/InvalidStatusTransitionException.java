package com.lendledger.exception;

import com.lendledger.enums.TransactionStatus;
import org.springframework.http.HttpStatus;

/**
 * 409 - thrown by the State pattern when a record tries an illegal status change,
 * e.g. SETTLED -> ACTIVE.
 */
public class InvalidStatusTransitionException extends BusinessRuleException {

    private final TransactionStatus from;
    private final TransactionStatus to;

    public InvalidStatusTransitionException(TransactionStatus from, TransactionStatus to) {
        super(HttpStatus.CONFLICT, "Cannot change status from " + from + " to " + to
                + ". Allowed next statuses: " + from.allowedNext());
        this.from = from;
        this.to = to;
    }

    public TransactionStatus getFrom() {
        return from;
    }

    public TransactionStatus getTo() {
        return to;
    }
}
