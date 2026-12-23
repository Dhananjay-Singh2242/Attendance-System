package com.ampliedtech.attendance.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import com.ampliedtech.attendance.dto.response.AttendancePageResponse;
import com.ampliedtech.attendance.dto.response.EmployeeDayResponse;
import com.ampliedtech.attendance.dto.response.MonthAttendanceResponse;
import com.ampliedtech.attendance.dto.response.MonthlyReportResponse;
import com.ampliedtech.attendance.dto.response.OverviewResponse;
import com.ampliedtech.attendance.entity.User;
import com.ampliedtech.attendance.enums.DayStatus;

/** Read side of attendance: turns stored check-ins into days, including absences nobody recorded. */
public interface AttendanceReportService {

    /** @param month null for the current month */
    MonthAttendanceResponse getMonth(User user, YearMonth month);

    /** @param month null for the current month */
    MonthAttendanceResponse getMonth(Long userId, YearMonth month);

    OverviewResponse getTodayOverview();

    /** @param from null for today; @param to null for from; @param status and @param query null for all */
    AttendancePageResponse search(LocalDate from, LocalDate to, DayStatus status, String query, int page, int size);

    /** Everything {@link #search} would page through. */
    List<EmployeeDayResponse> findAll(LocalDate from, LocalDate to, DayStatus status, String query);

    /** @param month null for the current month */
    MonthlyReportResponse getMonthlyReport(YearMonth month);
}
