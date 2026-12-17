package com.lendledger.enums;

/**
 * How a group expense is divided between the people who took part.
 * Each value has its own {@code SplitStrategy} class (Strategy pattern).
 */
public enum SplitType {
    /** Everybody pays the same part. Values are ignored. */
    EQUAL,
    /** Every value is an exact amount in Taka; together they must equal the total. */
    EXACT,
    /** Every value is a percentage; together they must be 100. */
    PERCENTAGE,
    /** Every value is a weight, e.g. 2 : 1 : 1 (someone who ate twice as much). */
    SHARES
}
