package com.lendledger.enums;

/**
 * What a notification is about. The frontend uses it to choose an icon.
 */
public enum NotificationType {
    /** Someone recorded a transaction with you and asks you to confirm it. */
    CONFIRMATION_REQUEST,
    /** The other person confirmed your record. */
    CONFIRMED,
    /** The other person rejected your record. */
    REJECTED,
    /** The owner cancelled a record that involves you. */
    CANCELLED,
    /** A repayment was recorded. */
    REPAYMENT,
    /** A lent item was marked as returned. */
    ITEM_RETURNED,
    /** Automatic reminder: the due date is close. */
    DUE_SOON,
    /** The due date has passed. */
    OVERDUE,
    /** The owner sent you a manual reminder. */
    REMINDER,

    // ---------- Update 3: groups ----------
    /** Someone added you to an expense group. */
    GROUP_ADDED,
    /** A new group expense includes you. */
    GROUP_EXPENSE,
    /** A group member recorded a payment to or from you. */
    GROUP_SETTLEMENT
}
