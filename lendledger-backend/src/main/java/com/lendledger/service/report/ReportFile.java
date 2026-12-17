package com.lendledger.service.report;

/**
 * A finished report: the file name the browser should save it as, and its bytes.
 */
public record ReportFile(String fileName, byte[] content) {

    public static final String XLSX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
}
