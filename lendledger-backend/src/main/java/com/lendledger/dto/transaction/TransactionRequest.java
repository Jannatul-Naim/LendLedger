package com.lendledger.dto.transaction;

import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionType;

import java.time.LocalDate;

/**
 * INTERFACE shared by the two "create" requests.
 * <p>
 * The TransactionFactory only needs to know this interface: it asks {@link #type()}
 * and then builds the right subclass. Adding a new record type later means adding a
 * new request class that implements this interface.
 */
public interface TransactionRequest {

    TransactionType type();

    Long contactId();

    TransactionDirection direction();

    LocalDate transactionDate();

    /** Due date (money) or expected return date (item). */
    LocalDate dueDate();

    String note();
}
