package com.lendledger.dto.group;

import java.math.BigDecimal;

/**
 * One person's part of an expense.
 *
 * @param splitValue what was typed (percent / weight / exact amount); null for an equal split
 */
public record ExpenseShareResponse(
        Long userId,
        String fullName,
        BigDecimal amount,
        BigDecimal splitValue
) {
}
