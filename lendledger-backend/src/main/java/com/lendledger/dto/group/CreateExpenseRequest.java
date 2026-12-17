package com.lendledger.dto.group;

import com.lendledger.enums.SplitType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Body of POST /api/groups/{id}/expenses.
 * The server divides {@code amount} between {@code shares} with the chosen {@link SplitType}.
 */
public record CreateExpenseRequest(

        @NotBlank(message = "Description is required")
        @Size(max = 150, message = "Description must be at most 150 characters")
        String description,

        @NotNull(message = "Amount is required")
        @Positive(message = "Amount must be greater than zero")
        @Digits(integer = 13, fraction = 2, message = "Amount can have at most 13 digits and 2 decimals")
        BigDecimal amount,

        @NotNull(message = "Choose who paid")
        Long paidByUserId,

        @NotNull(message = "Date is required")
        @PastOrPresent(message = "Date cannot be in the future")
        LocalDate expenseDate,

        @NotNull(message = "Split type is required")
        SplitType splitType,

        @NotEmpty(message = "Choose at least one person to split with")
        @Size(max = 50, message = "Too many people in one expense")
        List<@Valid @NotNull ExpenseShareRequest> shares,

        @Size(max = 500, message = "Note must be at most 500 characters")
        String note
) {
}
