package com.lendledger.enums;

/**
 * Security roles. Spring Security expects authorities like "ROLE_USER",
 * so {@link #authority()} adds the prefix for us.
 */
public enum Role {
    USER,
    ADMIN;

    public String authority() {
        return "ROLE_" + name();
    }
}
