package com.ampliedtech.attendance.document;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.mongodb.core.mapping.Document;

/** Asks to replace one day's sessions. */
@Document(collection = "correctionRequest")
public class CorrectionRequest extends EmployeeRequest {
    private LocalDate date;
    private List<AttendanceSession> requestedSessions;
    /** What was recorded before the decision, kept so an approved change can be traced. */
    private List<AttendanceSession> previousSessions;

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public List<AttendanceSession> getRequestedSessions() { return requestedSessions; }
    public void setRequestedSessions(List<AttendanceSession> requestedSessions) { this.requestedSessions = requestedSessions; }
    public List<AttendanceSession> getPreviousSessions() { return previousSessions; }
    public void setPreviousSessions(List<AttendanceSession> previousSessions) { this.previousSessions = previousSessions; }
}
