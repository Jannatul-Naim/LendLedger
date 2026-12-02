package com.lendledger.dto.transaction;

import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.enums.TransactionType;

import java.time.LocalDate;

/**
 * Query parameters of GET /api/transactions. Every field is optional:
 * <pre>
 * ?type=MONEY&amp;direction=LEND&amp;status=ACTIVE&amp;contactId=3&amp;from=2026-01-01&amp;to=2026-12-31&amp;q=camera
 * </pre>
 * Paging/sorting (page, size, sort) are handled separately by Spring's Pageable.
 *
 * @param from earliest transaction date (inclusive)
 * @param to   latest transaction date (inclusive)
 * @param q    free text: note, contact name or item name
 */
public record TransactionFilter(
        TransactionType type,
        TransactionDirection direction,
        TransactionStatus status,
        Long contactId,
        LocalDate from,
        LocalDate to,
        String q
) {
}
