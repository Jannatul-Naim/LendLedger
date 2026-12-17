package com.lendledger.dto.group;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Everything the group page needs in one call: members and balances.
 * (Expenses and settlements have their own endpoints.)
 */
public record GroupDetailResponse(
        Long id,
        String name,
        String description,
        Long ownerId,
        String ownerName,
        boolean owner,
        LocalDateTime createdAt,
        List<GroupMemberResponse> members,
        List<MemberBalanceResponse> balances,
        BigDecimal totalExpenses,
        int expenseCount,
        BigDecimal myBalance
) {
}
