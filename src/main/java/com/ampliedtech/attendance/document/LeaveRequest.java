package com.ampliedtech.attendance.document;

import java.time.LocalDate;

import org.springframework.data.mongodb.core.mapping.Document;

import com.ampliedtech.attendance.enums.LeaveType;

@Document(collection = "leaveRequest")
public class LeaveRequest extends EmployeeRequest {
    private LeaveType type;
    private LocalDate from;
    private LocalDate to;
    /** Working days between from and to, fixed when the request is made. */
    private int days;

    public LeaveType getType() { return type; }
    public void setType(LeaveType type) { this.type = type; }
    public LocalDate getFrom() { return from; }
    public void setFrom(LocalDate from) { this.from = from; }
    public LocalDate getTo() { return to; }
    public void setTo(LocalDate to) { this.to = to; }
    public int getDays() { return days; }
    public void setDays(int days) { this.days = days; }
}
