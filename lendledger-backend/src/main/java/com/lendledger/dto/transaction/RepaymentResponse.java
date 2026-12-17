package com.lendledger.dto.transaction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * One row of the repayment history.
 */
public record RepaymentResponse(
        Long id,
        BigDecimal amount,
        LocalDate paidDate,
        String note,
        LocalDateTime createdAt
) {
}
