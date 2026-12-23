package com.ampliedtech.attendance.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import org.slf4j.MDC;

import com.ampliedtech.attendance.logging.LoggingConstants;

import java.time.Instant;
import java.util.Map;

/**
 * Standard API error response body. Used by GlobalExceptionHandler.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiError {

    private final String errorCode;
    private final String message;
    private final int status;
    private final Instant timestamp;
    private final Map<String, String> details;
    /** Same id as in the server logs and the X-Request-Id header, so users can quote it in bug reports. */
    private final String requestId;

    public ApiError(String errorCode, String message, int status, Map<String, String> details) {
        this.errorCode = errorCode;
        this.message = message;
        this.status = status;
        this.timestamp = Instant.now();
        this.details = details;
        this.requestId = MDC.get(LoggingConstants.MDC_REQUEST_ID);
    }

    public static ApiError of(String errorCode, String message, int status) {
        return new ApiError(errorCode, message, status, null);
    }

    public static ApiError of(String errorCode, String message, int status, Map<String, String> details) {
        return new ApiError(errorCode, message, status, details);
    }

    public String getErrorCode() { return errorCode; }
    public String getMessage() { return message; }
    public int getStatus() { return status; }
    public Instant getTimestamp() { return timestamp; }
    public Map<String, String> getDetails() { return details; }
    public String getRequestId() { return requestId; }
}
