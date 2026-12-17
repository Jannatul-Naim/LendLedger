package com.lendledger.event;

/**
 * The scheduler found that the due date has passed (status is now OVERDUE).
 */
public class TransactionOverdueEvent extends TransactionEvent {

    public TransactionOverdueEvent(Long transactionId) {
        super(transactionId);
    }
}
