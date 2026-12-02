package com.lendledger.dto.transaction;

import com.lendledger.enums.ItemCondition;
import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionType;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Fields of POST /api/transactions/item.
 * <p>
 * This endpoint is multipart/form-data (because of the optional photo), so these
 * values arrive as normal form fields and Spring binds them into this record.
 * The photo itself is a separate part called "photo".
 */
public record CreateItemTransactionRequest(

        @NotNull(message = "Contact is required")
        Long contactId,

        @NotNull(message = "Direction (LEND or BORROW) is required")
        TransactionDirection direction,

        @NotBlank(message = "Item name is required")
        @Size(max = 100, message = "Item name must be at most 100 characters")
        String itemName,

        @Size(max = 500, message = "Description must be at most 500 characters")
        String description,

        @NotNull(message = "Condition is required (NEW, GOOD, FAIR or DAMAGED)")
        ItemCondition conditionGiven,

        @NotNull(message = "Date is required")
        @PastOrPresent(message = "Date cannot be in the future")
        LocalDate transactionDate,

        @FutureOrPresent(message = "Expected return date cannot be in the past")
        LocalDate expectedReturnDate,

        @Size(max = 500, message = "Note must be at most 500 characters")
        String note
) implements TransactionRequest {

    @Override
    public TransactionType type() {
        return TransactionType.ITEM;
    }

    /** For items, the "due date" of the interface is the expected return date. */
    @Override
    public LocalDate dueDate() {
        return expectedReturnDate;
    }
}
