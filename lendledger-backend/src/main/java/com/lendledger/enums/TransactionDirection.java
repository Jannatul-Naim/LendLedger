package com.lendledger.enums;

/**
 * Direction of a record, always seen from the point of view of the record owner.
 * LEND   = I gave money/an item to the contact (they owe me).
 * BORROW = I received money/an item from the contact (I owe them).
 */
public enum TransactionDirection {
    LEND,
    BORROW
}
