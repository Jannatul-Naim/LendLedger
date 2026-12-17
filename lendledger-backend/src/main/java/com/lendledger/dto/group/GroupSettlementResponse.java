package com.lendledger.dto.group;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * "fromName paid toName amount" inside a group.
 */
public record GroupSettlementResponse(
        Long id,
        Long fromUserId,
        String fromName,
        Long toUserId,
        String toName,
        BigDecimal amount,
        LocalDate settledDate,
        String note,
        Long createdByUserId,
        String createdByName,
        boolean canDelete,
        LocalDateTime createdAt
) {
}
