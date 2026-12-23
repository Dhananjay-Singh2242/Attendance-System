package com.ampliedtech.attendance.dto.response;

import java.util.List;

public record AttendancePageResponse(
        String timeZone,
        int page,
        int totalPages,
        long totalElements,
        List<EmployeeDayResponse> content) {
}
