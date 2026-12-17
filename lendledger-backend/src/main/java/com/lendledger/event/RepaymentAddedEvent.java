package com.lendledger.event;

import java.math.BigDecimal;

/**
 * A repayment was added to a money record.
 */
public class RepaymentAddedEvent extends TransactionEvent {

    private final BigDecimal amount;

    public RepaymentAddedEvent(Long transactionId, BigDecimal amount) {
        super(transactionId);
        this.amount = amount;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
