package com.ampliedtech.attendance.dto.response;

import java.time.LocalDate;
import java.util.List;

/** Totals per employee, up to today when the month is still running. */
public record MonthlyReportResponse(String month, LocalDate today, List<Row> employees) {

    /** userId is null when the account has been deleted. */
    public record Row(Long userId, String name, String email, MonthAttendanceResponse.Summary summary) {
    }
}
