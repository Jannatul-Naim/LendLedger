package com.lendledger.event;

/**
 * A lent/borrowed item was marked as returned.
 */
public class ItemReturnedEvent extends TransactionEvent {

    public ItemReturnedEvent(Long transactionId) {
        super(transactionId);
    }
}
