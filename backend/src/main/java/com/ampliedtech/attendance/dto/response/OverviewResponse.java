package com.ampliedtech.attendance.dto.response;

import java.time.LocalDate;
import java.util.List;

public record OverviewResponse(
        LocalDate date,
        String timeZone,
        boolean workingDay,
        long employees,
        long working,
        long checkedOut,
        long notIn,
        long onLeave,
        List<EmployeeDayResponse> people) {
}
