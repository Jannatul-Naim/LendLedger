package com.lendledger.service.report;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Workbook;

/**
 * The few cell styles every LendLedger report uses. A workbook may only hold a limited
 * number of styles, so we create each style ONCE per workbook and reuse it.
 */
public final class ExcelStyles {

    private final CellStyle header;
    private final CellStyle money;
    private final CellStyle date;
    private final CellStyle title;
    private final CellStyle bold;

    public ExcelStyles(Workbook workbook) {
        Font boldFont = workbook.createFont();
        boldFont.setBold(true);

        header = workbook.createCellStyle();
        header.setFont(boldFont);
        header.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        header.setBorderBottom(BorderStyle.THIN);

        money = workbook.createCellStyle();
        money.setDataFormat(workbook.createDataFormat().getFormat("#,##0.00"));

        date = workbook.createCellStyle();
        date.setDataFormat(workbook.createDataFormat().getFormat("dd mmm yyyy"));

        Font titleFont = workbook.createFont();
        titleFont.setBold(true);
        titleFont.setFontHeightInPoints((short) 14);
        title = workbook.createCellStyle();
        title.setFont(titleFont);

        bold = workbook.createCellStyle();
        bold.setFont(boldFont);
    }

    public CellStyle header() {
        return header;
    }

    public CellStyle money() {
        return money;
    }

    public CellStyle date() {
        return date;
    }

    public CellStyle title() {
        return title;
    }

    public CellStyle bold() {
        return bold;
    }
}
