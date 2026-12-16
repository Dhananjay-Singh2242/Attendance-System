package com.ampliedtech.attendance.enums;

/** How a day reads to people. Unlike AttendanceStatus it is derived on read, never stored. */
public enum DayStatus {
    /** Today only: no check-in yet. */
    NOT_IN,
    /** Today only: checked in now. */
    WORKING,
    /** Today only: checked out, may still come back, so the day is not judged yet. */
    CHECKED_OUT,
    PRESENT,
    HALF_DAY,
    /** Too few hours, or a working day without any check-in. */
    ABSENT,
    /** Approved leave and no check-in. */
    ON_LEAVE,
    /** A past day whose last session was never closed, so its hours are unknown. */
    MISSED_CHECKOUT
}
