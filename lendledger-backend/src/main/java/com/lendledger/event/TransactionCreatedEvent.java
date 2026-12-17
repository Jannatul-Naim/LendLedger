package com.lendledger.event;

/**
 * A new record was created (the counterparty must confirm it if the contact is linked).
 */
public class TransactionCreatedEvent extends TransactionEvent {

    public TransactionCreatedEvent(Long transactionId) {
        super(transactionId);
    }
}
