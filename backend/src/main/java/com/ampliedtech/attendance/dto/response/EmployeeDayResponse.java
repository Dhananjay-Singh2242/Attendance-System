package com.ampliedtech.attendance.dto.response;

/** userId is null when the employee's account has been deleted but their attendance remains. */
public record EmployeeDayResponse(
        String keycloakId,
        Long userId,
        String name,
        String email,
        DayAttendanceResponse day) {
}
