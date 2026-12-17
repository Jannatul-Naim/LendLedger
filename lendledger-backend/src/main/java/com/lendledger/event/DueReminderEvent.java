package com.lendledger.event;

/**
 * A reminder about a due date.
 * manual = false: sent automatically by the scheduler (due date is close) -> owner + counterparty.
 * manual = true : the owner pressed "Send reminder" -> counterparty only.
 */
public class DueReminderEvent extends TransactionEvent {

    private final boolean manual;

    public DueReminderEvent(Long transactionId, boolean manual) {
        super(transactionId);
        this.manual = manual;
    }

    public boolean isManual() {
        return manual;
    }
}
