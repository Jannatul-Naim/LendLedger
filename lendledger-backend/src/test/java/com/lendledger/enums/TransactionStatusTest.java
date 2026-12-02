package com.lendledger.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the State pattern rules of TransactionStatus.
 */
class TransactionStatusTest {

    @ParameterizedTest(name = "{0} -> {1} is allowed")
    @CsvSource({
            "PENDING_CONFIRMATION, ACTIVE",
            "PENDING_CONFIRMATION, CANCELLED",
            "ACTIVE, PARTIALLY_PAID",
            "ACTIVE, OVERDUE",
            "ACTIVE, SETTLED",
            "ACTIVE, CANCELLED",
            "PARTIALLY_PAID, OVERDUE",
            "PARTIALLY_PAID, SETTLED",
            "OVERDUE, PARTIALLY_PAID",
            "OVERDUE, SETTLED"
    })
    void allowedTransitions(TransactionStatus from, TransactionStatus to) {
        assertTrue(from.canMoveTo(to));
    }

    @ParameterizedTest(name = "{0} -> {1} is NOT allowed")
    @CsvSource({
            "PENDING_CONFIRMATION, SETTLED",
            "PENDING_CONFIRMATION, PARTIALLY_PAID",
            "ACTIVE, PENDING_CONFIRMATION",
            "PARTIALLY_PAID, ACTIVE",
            "PARTIALLY_PAID, CANCELLED",
            "OVERDUE, ACTIVE",
            "OVERDUE, CANCELLED",
            "SETTLED, ACTIVE",
            "CANCELLED, ACTIVE"
    })
    void forbiddenTransitions(TransactionStatus from, TransactionStatus to) {
        assertFalse(from.canMoveTo(to));
    }

    @ParameterizedTest
    @EnumSource(value = TransactionStatus.class, names = {"SETTLED", "CANCELLED"})
    @DisplayName("SETTLED and CANCELLED are final")
    void finalStatesHaveNoNextState(TransactionStatus status) {
        assertTrue(status.isFinal());
        assertTrue(status.allowedNext().isEmpty());
        for (TransactionStatus any : TransactionStatus.values()) {
            assertFalse(status.canMoveTo(any));
        }
    }

    @ParameterizedTest
    @EnumSource(TransactionStatus.class)
    @DisplayName("No status can move to itself")
    void noSelfTransition(TransactionStatus status) {
        assertFalse(status.canMoveTo(status));
    }

    @Test
    void canMoveToNullIsFalse() {
        assertFalse(TransactionStatus.ACTIVE.canMoveTo(null));
    }

    @Test
    @DisplayName("Only PENDING_CONFIRMATION and ACTIVE are editable")
    void editableStatuses() {
        EnumSet<TransactionStatus> editable = EnumSet.noneOf(TransactionStatus.class);
        for (TransactionStatus s : TransactionStatus.values()) {
            if (s.isEditable()) editable.add(s);
        }
        assertEquals(EnumSet.of(TransactionStatus.PENDING_CONFIRMATION, TransactionStatus.ACTIVE), editable);
    }
}
