package com.lendledger.dto.common;

/**
 * A simple {"message": "..."} answer, e.g. after changing the password.
 */
public record MessageResponse(String message) {
}
