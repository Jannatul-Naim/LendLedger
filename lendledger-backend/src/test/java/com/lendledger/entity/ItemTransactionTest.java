package com.lendledger.entity;

import com.lendledger.enums.ItemCondition;
import com.lendledger.enums.Role;
import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.InvalidStatusTransitionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Business rules for returning an item (pure Java).
 */
class ItemTransactionTest {

    private static final LocalDate TODAY = LocalDate.now();

    private User owner;
    private Contact contact;

    @BeforeEach
    void setUp() {
        owner = new User("Rahim", "rahim@test.com", null, "hash", Role.USER);
        contact = new Contact(owner, "Karim", "01711111111", null, null);
    }

    private ItemTransaction newItem(TransactionStatus status) {
        return new ItemTransaction(owner, contact, TransactionDirection.LEND, "Camera", "Canon", ItemCondition.GOOD,
                null, TODAY.minusDays(5), TODAY.plusDays(5), null, status);
    }

    @Test
    void markReturnedSettlesTheRecord() {
        ItemTransaction item = newItem(TransactionStatus.ACTIVE);

        item.markReturned(ItemCondition.FAIR, TODAY);

        assertEquals(TransactionStatus.SETTLED, item.getStatus());
        assertTrue(item.isSettled());
        assertFalse(item.isOpen());
        assertEquals(ItemCondition.FAIR, item.getConditionReturned());
        assertEquals(TODAY, item.getReturnedDate());
    }

    @Test
    void overdueItemCanStillBeReturned() {
        ItemTransaction item = newItem(TransactionStatus.ACTIVE);
        item.markOverdue();
        item.markReturned(ItemCondition.GOOD, TODAY);
        assertEquals(TransactionStatus.SETTLED, item.getStatus());
    }

    @Test
    void returnDateCannotBeBeforeTransactionDate() {
        ItemTransaction item = newItem(TransactionStatus.ACTIVE);
        assertThrows(BusinessRuleException.class, () -> item.markReturned(ItemCondition.GOOD, TODAY.minusDays(6)));
        assertNull(item.getReturnedDate());
    }

    @Test
    void pendingItemCannotBeReturned() {
        ItemTransaction item = newItem(TransactionStatus.PENDING_CONFIRMATION);
        assertThrows(InvalidStatusTransitionException.class, () -> item.markReturned(ItemCondition.GOOD, TODAY));
        assertNull(item.getConditionReturned());
    }
}
