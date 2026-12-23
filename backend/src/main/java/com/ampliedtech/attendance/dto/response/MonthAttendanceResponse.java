package com.ampliedtech.attendance.dto.response;

import java.time.LocalDate;
import java.util.List;

/** days holds only days with something to show: days off and days before the first check-in are left out. */
public record MonthAttendanceResponse(
        String month,
        LocalDate today,
        String timeZone,
        String name,
        String email,
        DayAttendanceResponse todayAttendance,
        Summary summary,
        List<DayAttendanceResponse> days) {

    /** Counts finished days only; averageMinutes is per finished day with known hours. */
    public record Summary(long present, long halfDay, long absent, long onLeave, long missedCheckout,
            long totalMinutes, long averageMinutes) {
    }
}
