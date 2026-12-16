package com.ampliedtech.attendance.util;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * What day it is at the office, and which days are working days. Attendance dates must come from here,
 * not from LocalDate.now(), which follows the server's time zone (UTC in containers).
 */
@Component
public class WorkCalendar {
    private final Clock clock;
    private final Set<DayOfWeek> workingDays;

    public WorkCalendar(Clock clock, @Value("${app.attendance.working-days}") Set<DayOfWeek> workingDays) {
        this.clock = clock;
        this.workingDays = Set.copyOf(workingDays);
    }

    public Instant now() {
        return clock.instant();
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    public ZoneId zone() {
        return clock.getZone();
    }

    public boolean isWorkingDay(LocalDate date) {
        return workingDays.contains(date.getDayOfWeek());
    }

    public Duration untilMidnight() {
        return Duration.between(now(), today().plusDays(1).atStartOfDay(zone()));
    }
}
