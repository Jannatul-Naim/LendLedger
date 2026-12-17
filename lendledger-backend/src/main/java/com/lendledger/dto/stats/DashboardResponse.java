package com.lendledger.dto.stats;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Dashboard statistics, calculated by the Python service with pandas and
 * passed to the frontend unchanged (GET /api/stats/dashboard).
 */
public record DashboardResponse(
        Totals totals,
        List<MonthPoint> monthly,
        Map<String, Integer> statusCounts,
        Map<String, Integer> typeCounts,
        List<PersonBalance> topPeople,
        List<DueSoonRecord> dueSoon
) {

    /** The big numbers at the top of the dashboard. */
    public record Totals(double owedToMe, double iOwe, double net, double overdueAmount, int overdueCount,
                         int openRecords, int itemsLentOut, int itemsBorrowed, int settledRecords,
                         int pendingRecords) {
    }

    /** One bar of the "lent vs borrowed per month" chart. */
    public record MonthPoint(String month, String label, double lent, double borrowed) {
    }

    /** Money balance with one person. */
    public record PersonBalance(String name, double owedToMe, double iOwe, double net) {
    }

    /** An open record that is due within the next days. */
    public record DueSoonRecord(Long id, String personName, String type, String direction, String displayValue,
                                LocalDate dueDate, int daysLeft) {
    }
}
