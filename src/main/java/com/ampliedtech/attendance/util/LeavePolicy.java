package com.ampliedtech.attendance.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.ampliedtech.attendance.enums.LeaveType;

/** Working days of leave per calendar year. */
@Component
public class LeavePolicy {
    private final int casualDays;
    private final int sickDays;

    public LeavePolicy(@Value("${app.leave.casual-days}") int casualDays,
            @Value("${app.leave.sick-days}") int sickDays) {
        this.casualDays = casualDays;
        this.sickDays = sickDays;
    }

    /** Null when there is no limit */
    public Integer allowance(LeaveType type) {
        return switch (type) {
            case CASUAL -> casualDays;
            case SICK -> sickDays;
            case UNPAID -> null;
        };
    }
}
