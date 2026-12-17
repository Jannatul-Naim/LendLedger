package com.lendledger.dto.group;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * One row of the "My groups" list.
 *
 * @param myBalance &gt; 0 the group owes me, &lt; 0 I owe the group
 */
public record GroupSummaryResponse(
        Long id,
        String name,
        String description,
        Long ownerId,
        String ownerName,
        boolean owner,
        int memberCount,
        BigDecimal totalExpenses,
        BigDecimal myBalance,
        LocalDateTime createdAt
) {
}
