package com.lendledger.repository;

import com.lendledger.enums.TransactionStatus;

/**
 * Projection for "number of records per status" (admin overview).
 */
public interface StatusCount {

    TransactionStatus getStatus();

    Long getTotal();
}
