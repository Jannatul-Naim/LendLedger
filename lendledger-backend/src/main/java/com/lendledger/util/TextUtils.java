package com.lendledger.util;

/**
 * Tiny helpers for cleaning user input before it is saved.
 */
public final class TextUtils {

    private TextUtils() {
    }

    /** "  abc " -> "abc",  "   " -> null,  null -> null */
    public static String trimToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    /** Emails are compared case-insensitively, so we store them in lower case. */
    public static String normalizeEmail(String email) {
        String trimmed = trimToNull(email);
        return trimmed == null ? null : trimmed.toLowerCase();
    }
}
