package com.lendledger.event;

/**
 * The owner cancelled a record.
 */
public class TransactionCancelledEvent extends TransactionEvent {

    public TransactionCancelledEvent(Long transactionId) {
        super(transactionId);
    }
}
