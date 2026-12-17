package com.lendledger.service.report;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * A tiny BUILDER for one table-like Excel sheet: describe the columns once, then write any list of rows.
 * <pre>
 * new ExcelSheet&lt;Transaction&gt;()
 *         .text("Person", tx -&gt; tx.getContact().getName())
 *         .money("Amount", tx -&gt; ...)
 *         .date("Due date", Transaction::getDueDate)
 *         .write(workbook, styles, "Records", transactions);
 * </pre>
 * Generics ({@code <T>}) let the same class write transactions, expenses, balances ...
 *
 * @param <T> the type of one row
 */
public class ExcelSheet<T> {

    /** How a column's values are written. */
    private enum Kind { TEXT, MONEY, DATE, NUMBER }

    private record Column<T>(String header, Kind kind, Function<T, ?> value) {
    }

    private static final int MAX_WIDTH_CHARS = 50;

    private final List<Column<T>> columns = new ArrayList<>();

    public ExcelSheet<T> text(String header, Function<T, ?> value) {
        columns.add(new Column<>(header, Kind.TEXT, value));
        return this;
    }

    public ExcelSheet<T> money(String header, Function<T, BigDecimal> value) {
        columns.add(new Column<>(header, Kind.MONEY, value));
        return this;
    }

    public ExcelSheet<T> date(String header, Function<T, LocalDate> value) {
        columns.add(new Column<>(header, Kind.DATE, value));
        return this;
    }

    public ExcelSheet<T> number(String header, Function<T, ? extends Number> value) {
        columns.add(new Column<>(header, Kind.NUMBER, value));
        return this;
    }

    /** Create the sheet {@code name} with a header row and one row per element of {@code rows}. */
    public Sheet write(Workbook workbook, ExcelStyles styles, String name, List<T> rows) {
        Sheet sheet = workbook.createSheet(name);
        int[] widths = new int[columns.size()];

        Row headerRow = sheet.createRow(0);
        for (int c = 0; c < columns.size(); c++) {
            Cell cell = headerRow.createCell(c);
            cell.setCellValue(columns.get(c).header());
            cell.setCellStyle(styles.header());
            widths[c] = columns.get(c).header().length();
        }

        int r = 1;
        for (T item : rows) {
            Row row = sheet.createRow(r++);
            for (int c = 0; c < columns.size(); c++) {
                Column<T> column = columns.get(c);
                Object value = column.value().apply(item);
                widths[c] = Math.max(widths[c], writeCell(row.createCell(c), column.kind(), value, styles));
            }
        }

        // column widths from the longest value (POI's autoSizeColumn needs fonts installed on the server)
        for (int c = 0; c < columns.size(); c++) {
            sheet.setColumnWidth(c, Math.min(widths[c] + 2, MAX_WIDTH_CHARS) * 256);
        }
        sheet.createFreezePane(0, 1);   // header stays visible while scrolling
        return sheet;
    }

    /** Write one value; returns roughly how many characters wide it is. */
    private static int writeCell(Cell cell, Kind kind, Object value, ExcelStyles styles) {
        if (value == null) {
            return 0;
        }
        switch (kind) {
            case MONEY -> {
                cell.setCellValue(((BigDecimal) value).doubleValue());
                cell.setCellStyle(styles.money());
                return String.format("%,.2f", (BigDecimal) value).length();
            }
            case DATE -> {
                cell.setCellValue((LocalDate) value);
                cell.setCellStyle(styles.date());
                return 11;
            }
            case NUMBER -> {
                cell.setCellValue(((Number) value).doubleValue());
                return value.toString().length();
            }
            default -> {
                String text = value.toString();
                cell.setCellValue(text);
                return text.length();
            }
        }
    }
}
