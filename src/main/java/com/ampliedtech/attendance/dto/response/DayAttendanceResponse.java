package com.ampliedtech.attendance.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.ampliedtech.attendance.enums.DayStatus;

/** One employee's day. workedMinutes counts closed sessions only. */
public record DayAttendanceResponse(
        LocalDate date,
        DayStatus status,
        Instant firstCheckIn,
        Instant lastCheckOut,
        long workedMinutes,
        List<Session> sessions) {

    public record Session(Instant checkIn, Instant checkOut, long minutes) {
    }
}
