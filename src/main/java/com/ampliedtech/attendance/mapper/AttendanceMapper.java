package com.ampliedtech.attendance.mapper;

import com.ampliedtech.attendance.document.AttendanceDocument;
import com.ampliedtech.attendance.document.AttendanceSession;
import com.ampliedtech.attendance.dto.response.AttendanceResponse;
import com.ampliedtech.attendance.dto.response.AttendanceSummaryResponse;
import com.ampliedtech.attendance.dto.response.DayAttendanceResponse;

public class AttendanceMapper {
    private AttendanceMapper(){}
    public static AttendanceResponse toResponse(AttendanceDocument attendanceDocument){
        return new AttendanceResponse(attendanceDocument.getKeycloakId(), attendanceDocument.getEmail(),
        attendanceDocument.getDate(),attendanceDocument.getStatus());
    }

    public static DayAttendanceResponse.Session toSessionResponse(AttendanceSession session) {
        return new DayAttendanceResponse.Session(session.getCheckIn(), session.getCheckOut(),
                session.getDurationMinutes() != null ? session.getDurationMinutes() : 0);
    }

    public static AttendanceSummaryResponse toSummaryResponse(AttendanceDocument attendanceDocument){
        return new AttendanceSummaryResponse(attendanceDocument.getDate(), attendanceDocument.getStatus());
    }
}
