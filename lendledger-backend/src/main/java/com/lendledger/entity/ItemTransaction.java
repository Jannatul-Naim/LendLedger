package com.lendledger.entity;

import com.lendledger.enums.ItemCondition;
import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.enums.TransactionType;
import com.lendledger.exception.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * An item lend/borrow record (book, camera, charger ...).
 * <p>
 * The inherited {@code dueDate} is used as the "expected return date".
 * The item is settled once {@link #markReturned} has been called.
 */
@Entity
@Table(name = "item_transactions")
@PrimaryKeyJoinColumn(name = "id")
@DiscriminatorValue("ITEM")
public class ItemTransaction extends Transaction {

    @Column(name = "item_name", nullable = false, length = 100)
    private String itemName;

    @Column(length = 500)
    private String description;

    @Column(name = "photo_url", length = 255)
    private String photoUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "condition_given", nullable = false, columnDefinition = "VARCHAR(20)")
    private ItemCondition conditionGiven;

    /** Filled when the item comes back (Update 2). */
    @Enumerated(EnumType.STRING)
    @Column(name = "condition_returned", columnDefinition = "VARCHAR(20)")
    private ItemCondition conditionReturned;

    @Column(name = "returned_date")
    private LocalDate returnedDate;

    protected ItemTransaction() {
    }

    public ItemTransaction(User owner, Contact contact, TransactionDirection direction,
                           String itemName, String description, ItemCondition conditionGiven,
                           String photoUrl, LocalDate transactionDate, LocalDate expectedReturnDate,
                           String note, TransactionStatus initialStatus) {
        super(owner, contact, direction, transactionDate, expectedReturnDate, note, initialStatus);
        setItemDetails(itemName, description, conditionGiven);
        this.photoUrl = photoUrl;
    }

    // ---------- polymorphic methods ----------

    @Override
    public String getDisplayValue() {
        return itemName + " (" + conditionGiven + ")";
    }

    @Override
    public boolean isSettled() {
        return returnedDate != null;
    }

    @Override
    public TransactionType getType() {
        return TransactionType.ITEM;
    }

    // ---------- behaviour ----------

    /** The item came back. Moves the record to SETTLED (State pattern checks it is allowed). */
    public void markReturned(ItemCondition conditionReturned, LocalDate returnedDate) {
        if (conditionReturned == null || returnedDate == null) {
            throw new BusinessRuleException("Return condition and return date are required");
        }
        if (returnedDate.isBefore(getTransactionDate())) {
            throw new BusinessRuleException("Return date cannot be before the transaction date");
        }
        changeStatus(TransactionStatus.SETTLED);
        this.conditionReturned = conditionReturned;
        this.returnedDate = returnedDate;
    }

    /** Edit name/description/condition. Only while editable. */
    public void updateItemDetails(String itemName, String description, ItemCondition conditionGiven) {
        ensureEditable();
        setItemDetails(itemName, description, conditionGiven);
    }

    public void changePhoto(String photoUrl) {
        ensureEditable();
        this.photoUrl = photoUrl;
    }

    private void setItemDetails(String itemName, String description, ItemCondition conditionGiven) {
        if (itemName == null || itemName.isBlank()) {
            throw new BusinessRuleException("Item name is required");
        }
        if (conditionGiven == null) {
            throw new BusinessRuleException("Item condition is required");
        }
        this.itemName = itemName.trim();
        this.description = description;
        this.conditionGiven = conditionGiven;
    }

    // ---------- getters ----------

    public String getItemName() {
        return itemName;
    }

    public String getDescription() {
        return description;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public ItemCondition getConditionGiven() {
        return conditionGiven;
    }

    public ItemCondition getConditionReturned() {
        return conditionReturned;
    }

    public LocalDate getReturnedDate() {
        return returnedDate;
    }

    /** Friendly alias: for items the due date means "expected return date". */
    public LocalDate getExpectedReturnDate() {
        return getDueDate();
    }
}
