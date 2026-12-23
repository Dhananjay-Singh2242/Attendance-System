package com.ampliedtech.attendance.util;

import com.ampliedtech.attendance.constants.AttendanceConstants;
import com.ampliedtech.attendance.enums.AttendanceStatus;

public final class AttendanceRules {
    private AttendanceRules() {
    }

    public static AttendanceStatus statusFor(long totalMinutes) {
        if (totalMinutes <= AttendanceConstants.MINUTES_ABSENT_THRESHOLD) {
            return AttendanceStatus.ABSENT;
        }
        if (totalMinutes <= AttendanceConstants.MINUTES_HALF_DAY_THRESHOLD) {
            return AttendanceStatus.HALFDAY;
        }
        return AttendanceStatus.PRESENT;
    }
}
