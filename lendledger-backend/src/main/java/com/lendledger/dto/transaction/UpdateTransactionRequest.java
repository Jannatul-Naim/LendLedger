package com.lendledger.dto.transaction;

import com.lendledger.enums.ItemCondition;
import com.lendledger.enums.TransactionDirection;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Body of PUT /api/transactions/{id} (JSON) - works for BOTH types.
 * <ul>
 *   <li>Common fields: direction, transactionDate, dueDate, note.</li>
 *   <li>Money only: amount (required for money records).</li>
 *   <li>Item only: itemName, description, conditionGiven (required for item records).</li>
 * </ul>
 * Fields that do not belong to the record's type are ignored.
 * The contact cannot be changed - delete and re-create the record instead.
 */
public record UpdateTransactionRequest(

        @NotNull(message = "Direction (LEND or BORROW) is required")
        TransactionDirection direction,

        @NotNull(message = "Date is required")
        @PastOrPresent(message = "Date cannot be in the future")
        LocalDate transactionDate,

        LocalDate dueDate,

        @Size(max = 500, message = "Note must be at most 500 characters")
        String note,

        @Positive(message = "Amount must be greater than zero")
        @Digits(integer = 13, fraction = 2, message = "Amount can have at most 13 digits and 2 decimals")
        BigDecimal amount,

        @Size(max = 100, message = "Item name must be at most 100 characters")
        String itemName,

        @Size(max = 500, message = "Description must be at most 500 characters")
        String description,

        ItemCondition conditionGiven
) {
}
