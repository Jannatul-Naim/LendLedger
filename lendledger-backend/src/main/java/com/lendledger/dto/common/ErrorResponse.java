package com.lendledger.dto.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * The JSON body of EVERY error the API returns, for example:
 * <pre>
 * {
 *   "timestamp": "2026-12-02T10:15:30",
 *   "status": 400,
 *   "error": "Bad Request",
 *   "message": "Validation failed",
 *   "path": "/api/contacts",
 *   "fieldErrors": { "name": "Name is required" }
 * }
 * </pre>
 * fieldErrors is only present for validation errors.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
}
