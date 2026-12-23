package com.ampliedtech.attendance.controller;

import static net.logstash.logback.argument.StructuredArguments.kv;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ampliedtech.attendance.dto.request.ClientLogRequest;
import jakarta.validation.Valid;

/**
 * Receives warnings/errors from the React app so they land in the same log pipeline as the
 * backend, tagged with the reporting user's id. Authenticated (falls under /api/**).
 */
@RestController
@RequestMapping("/api/logs")
public class ClientLogController {

    private static final Logger log = LoggerFactory.getLogger("frontend");

    @PostMapping("/client")
    public ResponseEntity<Void> clientLog(@Valid @RequestBody ClientLogRequest request) {
        String message = sanitize(request.getMessage());
        Object[] args = {
                kv("page", sanitize(request.getPage())),
                kv("failedRequestId", sanitize(request.getRequestId())),
                kv("stack", sanitize(request.getStack())),
                message
        };
        if (request.getLevel() == ClientLogRequest.Level.ERROR) {
            log.error("Frontend error {} {} {} : {}", args);
        } else {
            log.warn("Frontend warning {} {} {} : {}", args);
        }
        return ResponseEntity.noContent().build();
    }

    /** Strip line breaks so a client cannot forge extra lines in plain-text logs. */
    private static String sanitize(String value) {
        return value == null ? null : value.replaceAll("[\\r\\n]+", " | ");
    }
}
