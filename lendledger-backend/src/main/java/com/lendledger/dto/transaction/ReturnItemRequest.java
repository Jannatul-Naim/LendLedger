package com.lendledger.dto.transaction;

import com.lendledger.enums.ItemCondition;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import java.time.LocalDate;

/**
 * Body of POST /api/transactions/{id}/return.
 */
public record ReturnItemRequest(

        @NotNull(message = "Condition on return is required (NEW, GOOD, FAIR or DAMAGED)")
        ItemCondition conditionReturned,

        @NotNull(message = "Return date is required")
        @PastOrPresent(message = "Return date cannot be in the future")
        LocalDate returnedDate
) {
}
