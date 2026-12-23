package com.ampliedtech.attendance.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.ampliedtech.attendance.enums.RequestStatus;

/** recordedSessions is what the request wants replaced; null where it isn't looked up (an employee's own pending list). */
public record CorrectionRequestResponse(
        String id, String name, String email,
        LocalDate date,
        List<DayAttendanceResponse.Session> recordedSessions,
        List<DayAttendanceResponse.Session> requestedSessions,
        String reason, RequestStatus status, Instant createdAt, Instant decidedAt, String decidedBy, String decisionNote,
        boolean cancellable) {
}
