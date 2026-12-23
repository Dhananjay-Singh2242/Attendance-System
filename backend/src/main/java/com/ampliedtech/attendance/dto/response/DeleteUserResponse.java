package com.ampliedtech.attendance.dto.response;

import java.time.LocalDateTime;

public class DeleteUserResponse {
    private Long userId;
    private String message;
    private LocalDateTime timeStamp;

    public DeleteUserResponse() {}
    public DeleteUserResponse(Long userId, String message, LocalDateTime timeStamp) {
        this.userId = userId;
        this.message = message;
        this.timeStamp = timeStamp;
    }
    public Long getUserId() { return userId; }
    public String getMessage() { return message; }
    public LocalDateTime getTimeStamp() { return timeStamp; }
}