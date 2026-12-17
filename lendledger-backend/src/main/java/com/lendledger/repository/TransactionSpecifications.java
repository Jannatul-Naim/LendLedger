package com.lendledger.repository;

import com.lendledger.entity.ItemTransaction;
import com.lendledger.entity.MoneyTransaction;
import com.lendledger.entity.Transaction;
import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.enums.TransactionType;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

/**
 * Small, reusable WHERE-conditions for the transaction search.
 * <p>
 * Each method returns a {@link Specification} (one condition). The service combines
 * only the filters the user actually sent:
 * <pre>
 *   Specification.where(ownedBy(5)).and(hasStatus(ACTIVE)).and(dateFrom(...))
 * </pre>
 * A method returns {@code null} when its filter value is empty - Spring Data simply
 * ignores null specifications.
 */
public final class TransactionSpecifications {

    private TransactionSpecifications() {
        // utility class - no objects
    }

    /** Always applied: only the logged-in user's records. */
    public static Specification<Transaction> ownedBy(Long ownerId) {
        return (root, query, cb) -> cb.equal(root.get("owner").get("id"), ownerId);
    }

    /**
     * Records that OTHER users created where I am the counterparty
     * (their contact is linked to my account) - the "Shared with me" list.
     */
    public static Specification<Transaction> sharedWith(Long userId) {
        return (root, query, cb) -> cb.equal(root.get("contact").get("linkedUser").get("id"), userId);
    }

    /** MONEY or ITEM - checks the real subclass of the row. */
    public static Specification<Transaction> hasType(TransactionType type) {
        if (type == null) return null;
        Class<? extends Transaction> javaType =
                (type == TransactionType.MONEY) ? MoneyTransaction.class : ItemTransaction.class;
        return (root, query, cb) -> cb.equal(root.type(), javaType);
    }

    public static Specification<Transaction> hasDirection(TransactionDirection direction) {
        if (direction == null) return null;
        return (root, query, cb) -> cb.equal(root.get("direction"), direction);
    }

    public static Specification<Transaction> hasStatus(TransactionStatus status) {
        if (status == null) return null;
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Transaction> hasContact(Long contactId) {
        if (contactId == null) return null;
        return (root, query, cb) -> cb.equal(root.get("contact").get("id"), contactId);
    }

    /** transactionDate >= from */
    public static Specification<Transaction> dateFrom(LocalDate from) {
        if (from == null) return null;
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("transactionDate"), from);
    }

    /** transactionDate <= to */
    public static Specification<Transaction> dateTo(LocalDate to) {
        if (to == null) return null;
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("transactionDate"), to);
    }

    /**
     * Free-text search in the note, the contact name and the item name (the owner's own lists).
     */
    public static Specification<Transaction> matchesText(String text) {
        return matchesTextIn(text, "contact", "name");
    }

    /**
     * Free-text search for the "Shared with me" list: note, item name and the OWNER's name
     * (the contact name there is just the viewer's own name in someone else's book).
     */
    public static Specification<Transaction> matchesTextShared(String text) {
        return matchesTextIn(text, "owner", "fullName");
    }

    /**
     * The item name lives in the subclass table, so we use a sub-query:
     * "... OR t.id IN (select i.id from ItemTransaction i where i.itemName like ...)".
     */
    private static Specification<Transaction> matchesTextIn(String text, String personPath, String nameField) {
        if (text == null || text.isBlank()) return null;
        String pattern = "%" + text.trim().toLowerCase() + "%";
        return (root, query, cb) -> {
            Subquery<Long> items = query.subquery(Long.class);
            Root<ItemTransaction> item = items.from(ItemTransaction.class);
            items.select(item.get("id")).where(cb.like(cb.lower(item.get("itemName")), pattern));

            return cb.or(
                    cb.like(cb.lower(root.get("note")), pattern),
                    cb.like(cb.lower(root.get(personPath).get(nameField)), pattern),
                    root.get("id").in(items)
            );
        };
    }
}
