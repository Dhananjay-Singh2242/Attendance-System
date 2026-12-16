package com.ampliedtech.attendance.dto.response;

import java.time.LocalDate;

import com.ampliedtech.attendance.enums.AttendanceStatus;

public class AttendanceSummaryResponse {
    private LocalDate date;
    private AttendanceStatus status;

    public AttendanceSummaryResponse() {}
    public AttendanceSummaryResponse(LocalDate date, AttendanceStatus status) {
        this.date = date;
        this.status = status;
    }
    public LocalDate getDate() { return date; }
    public AttendanceStatus getStatus() { return status; }
}
