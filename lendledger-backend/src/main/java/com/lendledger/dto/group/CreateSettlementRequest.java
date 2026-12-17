package com.lendledger.dto.group;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Body of POST /api/groups/{id}/settlements: "fromUser paid toUser this amount".
 * Only an amount - no payment method.
 */
public record CreateSettlementRequest(

        @NotNull(message = "Choose who paid")
        Long fromUserId,

        @NotNull(message = "Choose who received the money")
        Long toUserId,

        @NotNull(message = "Amount is required")
        @Positive(message = "Amount must be greater than zero")
        @Digits(integer = 13, fraction = 2, message = "Amount can have at most 13 digits and 2 decimals")
        BigDecimal amount,

        @NotNull(message = "Date is required")
        @PastOrPresent(message = "Date cannot be in the future")
        LocalDate settledDate,

        @Size(max = 500, message = "Note must be at most 500 characters")
        String note
) {
}
