package com.ampliedtech.attendance.logging;

import java.io.IOException;

import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Registered inside the security chain, after JWT authentication, so the caller's id is in
 * the MDC for every log line written by controllers and services. Also stored as a request
 * attribute because the security context is already cleared when the access log is written.
 * Not a @Component: it must only run inside the security chain.
 */
public class UserMdcFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt && jwt.getSubject() != null) {
            MDC.put(LoggingConstants.MDC_USER_ID, jwt.getSubject());
            request.setAttribute(LoggingConstants.MDC_USER_ID, jwt.getSubject());
        }
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(LoggingConstants.MDC_USER_ID);
        }
    }
}
