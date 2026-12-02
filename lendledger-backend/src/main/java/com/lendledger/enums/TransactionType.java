package com.lendledger.enums;

/**
 * The two kinds of record. Used by the TransactionFactory and by the "type" filter.
 * The value is also stored in the discriminator column "tx_type" of the transactions table.
 */
public enum TransactionType {
    MONEY,
    ITEM
}
