package com.lendledger.event;

/**
 * The counterparty rejected a pending record (it is now CANCELLED).
 */
public class TransactionRejectedEvent extends TransactionEvent {

    public TransactionRejectedEvent(Long transactionId) {
        super(transactionId);
    }
}
