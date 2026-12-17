package com.lendledger.event;

/**
 * OBSERVER PATTERN - base class of every "something happened to a record" event.
 * <p>
 * Services only PUBLISH events (they do not know who is interested).
 * {@link TransactionNotificationListener} OBSERVES them and sends notifications.
 * New reactions (e.g. an audit log) can be added later as new listeners without
 * touching the services.
 * <p>
 * Events only carry the record id; the listener loads fresh data after the
 * database transaction has been committed.
 */
public abstract class TransactionEvent {

    private final Long transactionId;

    protected TransactionEvent(Long transactionId) {
        this.transactionId = transactionId;
    }

    public Long getTransactionId() {
        return transactionId;
    }
}
