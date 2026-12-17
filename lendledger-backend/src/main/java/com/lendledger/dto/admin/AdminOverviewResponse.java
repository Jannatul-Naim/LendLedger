package com.lendledger.dto.admin;

import java.util.Map;

/**
 * System-wide numbers for the admin page (GET /api/admin/overview).
 */
public record AdminOverviewResponse(
        long users,
        long admins,
        long contacts,
        long transactions,
        long groups,
        long groupExpenses,
        long chatMessages,
        long notifications,
        Map<String, Long> transactionsByStatus
) {
}
