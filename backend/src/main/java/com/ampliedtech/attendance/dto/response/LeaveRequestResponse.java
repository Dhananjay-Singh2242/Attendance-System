package com.ampliedtech.attendance.dto.response;

import java.time.Instant;
import java.time.LocalDate;

import com.ampliedtech.attendance.enums.LeaveType;
import com.ampliedtech.attendance.enums.RequestStatus;

public record LeaveRequestResponse(
        String id, String name, String email,
        LeaveType type, LocalDate from, LocalDate to, int days,
        String reason, RequestStatus status, Instant createdAt, Instant decidedAt, String decidedBy, String decisionNote,
        boolean cancellable) {
}
