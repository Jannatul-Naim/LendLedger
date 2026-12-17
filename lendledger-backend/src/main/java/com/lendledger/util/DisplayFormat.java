package com.lendledger.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formats money and dates the same way everywhere (record display values, notification texts).
 */
public final class DisplayFormat {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private DisplayFormat() {
    }

    /** 1500 -> "৳ 1,500.00" */
    public static String taka(BigDecimal amount) {
        return String.format(Locale.US, "৳ %,.2f", amount);
    }

    /** 2026-12-31 -> "31 Dec 2026" */
    public static String date(LocalDate date) {
        return date == null ? "-" : DATE.format(date);
    }
}
