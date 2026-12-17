package com.lendledger.event;

/**
 * The counterparty confirmed a pending record.
 */
public class TransactionConfirmedEvent extends TransactionEvent {

    public TransactionConfirmedEvent(Long transactionId) {
        super(transactionId);
    }
}
