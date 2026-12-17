package com.lendledger.dto.fastapi;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * What the Java backend sends to the Python service's POST /stats/dashboard.
 * Every record is already seen from the logged-in user's side
 * (for a shared record the direction is flipped).
 */
public record DashboardRequest(
        LocalDate today,
        int months,
        int dueSoonDays,
        List<RecordRow> records
) {

    /**
     * One lend/borrow record.
     *
     * @param amount          money records only (null for items)
     * @param remainingAmount money records only
     * @param shared          true if somebody else recorded it and I am the counterparty
     */
    public record RecordRow(Long id, String type, String direction, String status, String personName,
                            LocalDate transactionDate, LocalDate dueDate, BigDecimal amount,
                            BigDecimal remainingAmount, String displayValue, boolean shared) {
    }
}
