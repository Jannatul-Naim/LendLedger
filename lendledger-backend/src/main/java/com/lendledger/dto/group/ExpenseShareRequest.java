package com.lendledger.dto.group;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/**
 * One person taking part in an expense.
 * {@code value} depends on the split type: ignored for EQUAL, the amount for EXACT,
 * the percent for PERCENTAGE and the weight for SHARES.
 */
public record ExpenseShareRequest(

        @NotNull(message = "User is required")
        Long userId,

        @PositiveOrZero(message = "Split values cannot be negative")
        @Digits(integer = 13, fraction = 4, message = "Split values can have at most 4 decimals")
        BigDecimal value
) {
}
