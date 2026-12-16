package com.ampliedtech.attendance.logging;

import static net.logstash.logback.argument.StructuredArguments.kv;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Runs before Spring Security. Assigns a request id (reusing a safe incoming X-Request-Id),
 * puts it in the MDC so every log line of the request carries it, echoes it in the response,
 * and writes one access log line per API call.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger("http.access");
    private static final Pattern SAFE_REQUEST_ID = Pattern.compile("[A-Za-z0-9-]{8,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String requestId = resolveRequestId(request.getHeader(LoggingConstants.REQUEST_ID_HEADER));
        MDC.put(LoggingConstants.MDC_REQUEST_ID, requestId);
        response.setHeader(LoggingConstants.REQUEST_ID_HEADER, requestId);

        long start = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            if (shouldLog(request)) {
                logAccess(request, response, (System.nanoTime() - start) / 1_000_000);
            }
            MDC.remove(LoggingConstants.MDC_REQUEST_ID);
            MDC.remove(LoggingConstants.MDC_USER_ID);
        }
    }

    private void logAccess(HttpServletRequest request, HttpServletResponse response, long durationMs) {
        int status = response.getStatus();
        Object userId = request.getAttribute(LoggingConstants.MDC_USER_ID);
        if (userId != null) {
            MDC.put(LoggingConstants.MDC_USER_ID, userId.toString());
        }
        Object[] args = {
                kv("method", request.getMethod()),
                kv("path", request.getRequestURI()),
                kv("status", status),
                kv("durationMs", durationMs)
        };
        if (status >= 500) {
            log.warn("{} {} {} {}", args);
        } else {
            log.info("{} {} {} {}", args);
        }
    }

    /** Only API calls; health probes, CORS preflights and static assets would drown the useful lines. */
    private static boolean shouldLog(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri.startsWith("/api/") && !uri.equals("/api/health")
                && !"OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    /** Client-supplied ids are accepted only in a safe format to prevent log injection. */
    private static String resolveRequestId(String incoming) {
        if (incoming != null && SAFE_REQUEST_ID.matcher(incoming).matches()) {
            return incoming;
        }
        return UUID.randomUUID().toString();
    }
}
