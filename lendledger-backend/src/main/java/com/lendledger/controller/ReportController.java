package com.lendledger.controller;

import com.lendledger.dto.transaction.TransactionFilter;
import com.lendledger.security.UserPrincipal;
import com.lendledger.service.ReportService;
import com.lendledger.service.report.ReportFile;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Excel downloads (Apache POI).
 * <pre>
 * GET /api/reports/transactions.xlsx?type=&amp;direction=&amp;status=&amp;contactId=&amp;from=&amp;to=&amp;q=&amp;includeShared=true
 * GET /api/reports/groups/{id}.xlsx
 * </pre>
 * The filters are the same as on GET /api/transactions ({@link TransactionFilter}).
 */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/transactions.xlsx")
    public ResponseEntity<byte[]> transactions(@AuthenticationPrincipal UserPrincipal principal,
                                               TransactionFilter filter,
                                               @RequestParam(defaultValue = "true") boolean includeShared) {
        return download(reportService.transactionsReport(principal.getId(), filter, includeShared));
    }

    @GetMapping("/groups/{id}.xlsx")
    public ResponseEntity<byte[]> group(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return download(reportService.groupReport(principal.getId(), id));
    }

    /** Send the bytes as a file download ("Save as ..." in the browser). */
    private static ResponseEntity<byte[]> download(ReportFile file) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(ReportFile.XLSX_CONTENT_TYPE))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.fileName()).build().toString())
                .body(file.content());
    }
}
