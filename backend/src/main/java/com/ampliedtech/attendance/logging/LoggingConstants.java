package com.ampliedtech.attendance.logging;

public final class LoggingConstants {

    private LoggingConstants() {}

    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    public static final String MDC_REQUEST_ID = "requestId";
    /** Keycloak subject of the authenticated caller. Ids, not emails, so logs carry no PII. */
    public static final String MDC_USER_ID = "userId";
}
