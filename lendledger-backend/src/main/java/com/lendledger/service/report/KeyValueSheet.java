package com.lendledger.service.report;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;

import java.math.BigDecimal;

/**
 * A simple "label | value" sheet, used for the summary page of a report.
 */
public class KeyValueSheet {

    private final Sheet sheet;
    private final ExcelStyles styles;
    private int nextRow = 0;

    public KeyValueSheet(Workbook workbook, ExcelStyles styles, String name) {
        this.sheet = workbook.createSheet(name);
        this.styles = styles;
        sheet.setColumnWidth(0, 32 * 256);
        sheet.setColumnWidth(1, 24 * 256);
    }

    public KeyValueSheet title(String text) {
        Cell cell = sheet.createRow(nextRow++).createCell(0);
        cell.setCellValue(text);
        cell.setCellStyle(styles.title());
        nextRow++;   // empty line after the title
        return this;
    }

    public KeyValueSheet section(String text) {
        if (nextRow > 2) nextRow++;
        Cell cell = sheet.createRow(nextRow++).createCell(0);
        cell.setCellValue(text);
        cell.setCellStyle(styles.bold());
        return this;
    }

    public KeyValueSheet row(String label, String value) {
        Row row = sheet.createRow(nextRow++);
        row.createCell(0).setCellValue(label);
        row.createCell(1).setCellValue(value);
        return this;
    }

    public KeyValueSheet row(String label, long value) {
        Row row = sheet.createRow(nextRow++);
        row.createCell(0).setCellValue(label);
        row.createCell(1).setCellValue(value);
        return this;
    }

    public KeyValueSheet row(String label, BigDecimal value) {
        Row row = sheet.createRow(nextRow++);
        row.createCell(0).setCellValue(label);
        Cell cell = row.createCell(1);
        cell.setCellValue(value.doubleValue());
        cell.setCellStyle(styles.money());
        return this;
    }
}
