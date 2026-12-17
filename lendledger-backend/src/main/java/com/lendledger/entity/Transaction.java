package com.lendledger.entity;

import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.enums.TransactionType;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.InvalidStatusTransitionException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * ABSTRACTION + INHERITANCE.
 * <p>
 * A lend/borrow record. This class holds everything that money records and item
 * records have in common. It is abstract: you can never create a plain "Transaction",
 * only a {@link MoneyTransaction} or an {@link ItemTransaction}.
 * <p>
 * JPA JOINED inheritance: the common columns live in table "transactions";
 * each subclass has its own table (money_transactions / item_transactions) whose
 * primary key is also a foreign key to transactions.id.
 * <p>
 * ENCAPSULATION: there is NO setStatus(). The status only changes through
 * confirm(), cancel(), markOverdue() and the subclass methods addRepayment() /
 * markReturned(), and every change is checked by the State pattern
 * ({@link TransactionStatus#canMoveTo}).
 */
@Entity
@Table(name = "transactions")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "tx_type", discriminatorType = DiscriminatorType.STRING, length = 10)
public abstract class Transaction extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contact_id", nullable = false)
    private Contact contact;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "VARCHAR(10)")
    private TransactionDirection direction;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "VARCHAR(30)")
    private TransactionStatus status;

    /** The day the money/item was handed over. */
    @Column(name = "transaction_date", nullable = false)
    private LocalDate transactionDate;

    /** Due date (money) or expected return date (item). Optional. */
    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(length = 500)
    private String note;

    /** Last day a reminder was sent for this record (so we never remind twice on one day). */
    @Column(name = "last_reminder_date")
    private LocalDate lastReminderDate;

    protected Transaction() {
    }

    protected Transaction(User owner, Contact contact, TransactionDirection direction,
                          LocalDate transactionDate, LocalDate dueDate, String note,
                          TransactionStatus initialStatus) {
        if (initialStatus != TransactionStatus.PENDING_CONFIRMATION
                && initialStatus != TransactionStatus.ACTIVE) {
            throw new BusinessRuleException("A new record must start as PENDING_CONFIRMATION or ACTIVE");
        }
        validateDates(transactionDate, dueDate);
        this.owner = owner;
        this.contact = contact;
        this.direction = direction;
        this.transactionDate = transactionDate;
        this.dueDate = dueDate;
        this.note = note;
        this.status = initialStatus;
    }

    // =====================================================================
    //  Abstract methods - each subclass answers these in its own way
    //  (this is what makes the mixed list POLYMORPHIC).
    // =====================================================================

    /** Short human-readable value, e.g. "৳ 1,500.00" or "Camera (GOOD)". */
    public abstract String getDisplayValue();

    /** True when the money is fully repaid / the item is returned. */
    public abstract boolean isSettled();

    /** MONEY or ITEM. */
    public abstract TransactionType getType();

    // =====================================================================
    //  State changes (State pattern)
    // =====================================================================

    /**
     * The only place in the whole code base where the status field is written
     * after creation. Throws if the move is not allowed.
     */
    protected void changeStatus(TransactionStatus next) {
        if (!status.canMoveTo(next)) {
            throw new InvalidStatusTransitionException(status, next);
        }
        this.status = next;
    }

    /** The other person accepted the record (used in Update 2). */
    public void confirm() {
        changeStatus(TransactionStatus.ACTIVE);
    }

    /** The record is cancelled / rejected. */
    public void cancel() {
        changeStatus(TransactionStatus.CANCELLED);
    }

    /** The due date passed without settlement (used by the scheduler in Update 2). */
    public void markOverdue() {
        changeStatus(TransactionStatus.OVERDUE);
    }

    // =====================================================================
    //  Editing
    // =====================================================================

    /** Change the fields every record has. Only allowed while the record is editable. */
    public void updateCommonDetails(TransactionDirection direction, LocalDate transactionDate,
                                    LocalDate dueDate, String note) {
        ensureEditable();
        validateDates(transactionDate, dueDate);
        this.direction = direction;
        this.transactionDate = transactionDate;
        this.dueDate = dueDate;
        this.note = note;
    }

    /** Business rule: edit/delete only while PENDING_CONFIRMATION or ACTIVE. */
    public boolean isEditable() {
        return status.isEditable();
    }

    protected void ensureEditable() {
        if (!isEditable()) {
            throw new BusinessRuleException("Only records that are PENDING_CONFIRMATION or ACTIVE can be changed "
                    + "(this one is " + status + ")");
        }
    }

    /**
     * "Open" = confirmed and not finished yet: ACTIVE, PARTIALLY_PAID or OVERDUE.
     * Only open records can be repaid/returned, become overdue or get reminders.
     */
    public boolean isOpen() {
        return status == TransactionStatus.ACTIVE
                || status == TransactionStatus.PARTIALLY_PAID
                || status == TransactionStatus.OVERDUE;
    }

    // =====================================================================
    //  The other person (counterparty) and reminders
    // =====================================================================

    /** The registered user on the other side of this record, or null if the contact is not linked. */
    public User getCounterparty() {
        return contact == null ? null : contact.getLinkedUser();
    }

    public boolean hasCounterparty() {
        return getCounterparty() != null;
    }

    public boolean isCounterparty(Long userId) {
        User counterparty = getCounterparty();
        return counterparty != null && counterparty.getId() != null && counterparty.getId().equals(userId);
    }

    /** Remember that a reminder went out today. */
    public void recordReminderSent(LocalDate day) {
        this.lastReminderDate = day;
    }

    public boolean wasRemindedOn(LocalDate day) {
        return day != null && day.equals(lastReminderDate);
    }

    /** True when there is a due date, it has passed, and the record is still open. */
    public boolean isPastDue(LocalDate today) {
        return dueDate != null && today.isAfter(dueDate) && !status.isFinal() && !isSettled();
    }

    public boolean isOwnedBy(Long userId) {
        return owner != null && owner.getId() != null && owner.getId().equals(userId);
    }

    private static void validateDates(LocalDate transactionDate, LocalDate dueDate) {
        if (transactionDate == null) {
            throw new BusinessRuleException("Transaction date is required");
        }
        if (dueDate != null && dueDate.isBefore(transactionDate)) {
            throw new BusinessRuleException("Due date cannot be before the transaction date");
        }
    }

    // =====================================================================
    //  Getters (no setters!)
    // =====================================================================

    public User getOwner() {
        return owner;
    }

    public Contact getContact() {
        return contact;
    }

    public TransactionDirection getDirection() {
        return direction;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public LocalDate getTransactionDate() {
        return transactionDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public String getNote() {
        return note;
    }

    public LocalDate getLastReminderDate() {
        return lastReminderDate;
    }
}
