package com.lendledger.event;

/**
 * A new expense was added to a group. Everyone who has a share is told about it.
 */
public record GroupExpenseAddedEvent(Long expenseId) {
}
