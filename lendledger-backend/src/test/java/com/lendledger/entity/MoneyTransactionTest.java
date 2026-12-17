package com.lendledger.entity;

import com.lendledger.enums.Role;
import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.enums.TransactionType;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.InvalidStatusTransitionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the business rules inside MoneyTransaction (pure Java - no Spring, no database).
 */
class MoneyTransactionTest {

    private static final LocalDate TODAY = LocalDate.now();

    private User owner;
    private Contact contact;

    @BeforeEach
    void setUp() {
        owner = new User("Rahim", "rahim@test.com", null, "hash", Role.USER);
        contact = new Contact(owner, "Karim", "01711111111", null, null);
    }

    private MoneyTransaction newActive(String amount) {
        return new MoneyTransaction(owner, contact, TransactionDirection.LEND, new BigDecimal(amount),
                TODAY, TODAY.plusDays(30), "test", TransactionStatus.ACTIVE);
    }

    @Test
    void newRecordStartsUnpaid() {
        MoneyTransaction tx = newActive("1000");

        assertEquals(TransactionType.MONEY, tx.getType());
        assertEquals(TransactionStatus.ACTIVE, tx.getStatus());
        assertEquals(0, tx.getPaidAmount().signum());
        assertEquals(new BigDecimal("1000"), tx.getRemainingAmount());
        assertFalse(tx.isSettled());
        assertTrue(tx.isEditable());
    }

    @Test
    @DisplayName("Display value is formatted as Taka with 2 decimals (polymorphism)")
    void displayValue() {
        assertEquals("৳ 1,500.00", newActive("1500").getDisplayValue());
    }

    @Test
    void amountMustBePositive() {
        assertThrows(BusinessRuleException.class, () -> newActive("0"));
        assertThrows(BusinessRuleException.class, () -> newActive("-5"));
    }

    @Test
    void dueDateCannotBeBeforeTransactionDate() {
        assertThrows(BusinessRuleException.class, () -> new MoneyTransaction(owner, contact,
                TransactionDirection.BORROW, BigDecimal.TEN, TODAY, TODAY.minusDays(1), null,
                TransactionStatus.ACTIVE));
    }

    @Test
    void newRecordCannotStartAsSettled() {
        assertThrows(BusinessRuleException.class, () -> new MoneyTransaction(owner, contact,
                TransactionDirection.LEND, BigDecimal.TEN, TODAY, null, null, TransactionStatus.SETTLED));
    }

    @Test
    void partialRepaymentMovesToPartiallyPaid() {
        MoneyTransaction tx = newActive("1000");

        tx.addRepayment(new BigDecimal("400"));

        assertEquals(TransactionStatus.PARTIALLY_PAID, tx.getStatus());
        assertEquals(new BigDecimal("600"), tx.getRemainingAmount());
        assertFalse(tx.isEditable(), "after a repayment the record is locked");
    }

    @Test
    void fullRepaymentSettlesTheRecord() {
        MoneyTransaction tx = newActive("1000");

        tx.addRepayment(new BigDecimal("400"));
        tx.addRepayment(new BigDecimal("600"));

        assertEquals(TransactionStatus.SETTLED, tx.getStatus());
        assertTrue(tx.isSettled());
        assertEquals(0, tx.getRemainingAmount().signum());
    }

    @Test
    void cannotRepayMoreThanRemaining() {
        MoneyTransaction tx = newActive("1000");
        assertThrows(BusinessRuleException.class, () -> tx.addRepayment(new BigDecimal("1000.01")));
        assertEquals(TransactionStatus.ACTIVE, tx.getStatus(), "status unchanged after a rejected repayment");
    }

    @Test
    void cannotRepayPendingRecord() {
        MoneyTransaction tx = new MoneyTransaction(owner, contact, TransactionDirection.LEND, BigDecimal.TEN,
                TODAY, null, null, TransactionStatus.PENDING_CONFIRMATION);
        assertThrows(BusinessRuleException.class, () -> tx.addRepayment(BigDecimal.ONE));
    }

    @Test
    void cancelledRecordCannotBeReactivated() {
        MoneyTransaction tx = newActive("500");
        tx.cancel();

        assertEquals(TransactionStatus.CANCELLED, tx.getStatus());
        assertThrows(InvalidStatusTransitionException.class, tx::confirm);
        assertThrows(BusinessRuleException.class, () -> tx.changeAmount(BigDecimal.ONE));
    }

    @Test
    void overdueThenPartialPaymentFollowsStateRules() {
        MoneyTransaction tx = newActive("300");
        tx.markOverdue();

        tx.addRepayment(new BigDecimal("100"));

        assertEquals(TransactionStatus.PARTIALLY_PAID, tx.getStatus());
    }

    @Test
    void amountCanBeChangedWhileActive() {
        MoneyTransaction tx = newActive("300");
        tx.changeAmount(new BigDecimal("450.50"));
        assertEquals(new BigDecimal("450.50"), tx.getAmount());
    }

    @Test
    void pastDueDetection() {
        MoneyTransaction tx = newActive("300");
        assertFalse(tx.isPastDue(TODAY));
        assertTrue(tx.isPastDue(TODAY.plusDays(31)));
    }

    // ---------- Update 2: repayment history ----------

    @Test
    void repaymentsAreKeptAsHistory() {
        MoneyTransaction tx = newActive("1000");
        tx.addRepayment(new BigDecimal("300"), TODAY, "first part");
        tx.addRepayment(new BigDecimal("200"), TODAY, null);

        assertEquals(2, tx.getRepayments().size());
        assertEquals("first part", tx.getRepayments().get(0).getNote());
        assertEquals(new BigDecimal("500"), tx.getPaidAmount());
        // the list is read-only: history can only grow through addRepayment()
        assertThrows(UnsupportedOperationException.class, () -> tx.getRepayments().clear());
    }

    @Test
    void repaymentDateCannotBeBeforeTransactionDate() {
        MoneyTransaction tx = newActive("1000");
        assertThrows(BusinessRuleException.class,
                () -> tx.addRepayment(BigDecimal.ONE, TODAY.minusDays(1), null));
        assertTrue(tx.getRepayments().isEmpty());
    }
}
