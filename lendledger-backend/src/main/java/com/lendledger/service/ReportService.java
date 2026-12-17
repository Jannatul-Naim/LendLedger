package com.lendledger.service;

import com.lendledger.dto.transaction.TransactionFilter;
import com.lendledger.service.report.ReportFile;

/**
 * Excel (.xlsx) reports made with Apache POI (Update 3). No PDF.
 */
public interface ReportService {

    /**
     * The user's records (own + shared with him, seen from his side) with sheets
     * "Records", "Repayments" and "Summary". The same filters as the records list can be used.
     *
     * @param includeShared false = only the records the user created himself
     */
    ReportFile transactionsReport(Long userId, TransactionFilter filter, boolean includeShared);

    /** One group: expenses with every member's share, balances, payments and suggested payments. */
    ReportFile groupReport(Long userId, Long groupId);
}
