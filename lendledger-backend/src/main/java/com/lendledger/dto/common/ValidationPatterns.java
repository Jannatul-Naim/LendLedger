package com.lendledger.dto.common;

/**
 * Regular expressions shared by several DTOs.
 * They are compile-time constants, so they can be used inside annotations like @Pattern.
 */
public final class ValidationPatterns {

    /**
     * Optional phone number: empty, or 7-15 digits with an optional leading "+".
     * Examples: 01712345678, +8801712345678
     */
    public static final String OPTIONAL_PHONE = "^$|^\\+?[0-9]{7,15}$";

    public static final String PHONE_MESSAGE = "Phone must be 7-15 digits and may start with +";

    private ValidationPatterns() {
    }
}
