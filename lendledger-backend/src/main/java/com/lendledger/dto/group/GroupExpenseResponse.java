package com.lendledger.dto.group;

import com.lendledger.enums.SplitType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * One group expense with all its shares.
 *
 * @param canDelete true if the viewer created the expense or owns the group
 */
public record GroupExpenseResponse(
        Long id,
        String description,
        BigDecimal amount,
        LocalDate expenseDate,
        SplitType splitType,
        String note,
        Long paidByUserId,
        String paidByName,
        Long createdByUserId,
        String createdByName,
        boolean canDelete,
        List<ExpenseShareResponse> shares,
        LocalDateTime createdAt
) {
}
