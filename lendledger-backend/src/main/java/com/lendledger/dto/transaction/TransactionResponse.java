package com.lendledger.dto.transaction;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.lendledger.enums.ItemCondition;
import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.enums.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * ONE response type for both money and item records, so the frontend can show a
 * single mixed list. {@code displayValue} and {@code settled} come from the
 * polymorphic methods of each entity.
 * <p>
 * Exactly one of {@code money} / {@code item} is filled (the other is left out of the JSON).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TransactionResponse(
        Long id,
        TransactionType type,
        TransactionDirection direction,
        TransactionStatus status,
        String displayValue,
        boolean settled,
        boolean editable,
        boolean pastDue,
        Long contactId,
        String contactName,
        LocalDate transactionDate,
        LocalDate dueDate,
        String note,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        MoneyDetails money,
        ItemDetails item
) {

    /** Extra fields of a money record. */
    public record MoneyDetails(
            BigDecimal amount,
            BigDecimal paidAmount,
            BigDecimal remainingAmount
    ) {
    }

    /** Extra fields of an item record. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ItemDetails(
            String itemName,
            String description,
            String photoUrl,
            ItemCondition conditionGiven,
            ItemCondition conditionReturned,
            LocalDate expectedReturnDate,
            LocalDate returnedDate
    ) {
    }
}
