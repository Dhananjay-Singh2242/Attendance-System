package com.ampliedtech.attendance.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** A warning or error reported by the browser app. All fields are bounded; the content is untrusted. */
public class ClientLogRequest {

    public enum Level { WARN, ERROR }

    @NotNull(message = "Level is required")
    private Level level;
    @NotBlank(message = "Message is required")
    @Size(max = 1000, message = "Message must not exceed 1000 characters")
    private String message;
    @Size(max = 4000, message = "Stack must not exceed 4000 characters")
    private String stack;
    @Size(max = 500, message = "Page must not exceed 500 characters")
    private String page;
    @Size(max = 64, message = "Request id must not exceed 64 characters")
    private String requestId;

    public Level getLevel() { return level; }
    public void setLevel(Level level) { this.level = level; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getStack() { return stack; }
    public void setStack(String stack) { this.stack = stack; }
    public String getPage() { return page; }
    public void setPage(String page) { this.page = page; }
    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }
}
