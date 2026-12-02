package com.lendledger.dto.transaction;

import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Body of POST /api/transactions/money (JSON).
 * Only an amount - there are deliberately NO payment-method fields.
 */
public record CreateMoneyTransactionRequest(

        @NotNull(message = "Contact is required")
        Long contactId,

        @NotNull(message = "Direction (LEND or BORROW) is required")
        TransactionDirection direction,

        @NotNull(message = "Amount is required")
        @Positive(message = "Amount must be greater than zero")
        @Digits(integer = 13, fraction = 2, message = "Amount can have at most 13 digits and 2 decimals")
        BigDecimal amount,

        @NotNull(message = "Date is required")
        @PastOrPresent(message = "Date cannot be in the future")
        LocalDate transactionDate,

        @FutureOrPresent(message = "Due date cannot be in the past")
        LocalDate dueDate,

        @Size(max = 500, message = "Note must be at most 500 characters")
        String note
) implements TransactionRequest {

    @Override
    public TransactionType type() {
        return TransactionType.MONEY;
    }
}
