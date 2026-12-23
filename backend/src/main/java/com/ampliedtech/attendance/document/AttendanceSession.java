package com.ampliedtech.attendance.document;

import java.time.Instant;

public class AttendanceSession {
    private Instant checkIn;
    private Instant checkOut;
    private Long durationMinutes;

    public AttendanceSession() {}
    public AttendanceSession(Instant checkIn, Instant checkOut, Long durationMinutes) {
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.durationMinutes = durationMinutes;
    }
    public Instant getCheckIn() { return checkIn; }
    public void setCheckIn(Instant checkIn) { this.checkIn = checkIn; }
    public Instant getCheckOut() { return checkOut; }
    public void setCheckOut(Instant checkOut) { this.checkOut = checkOut; }
    public Long getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(long durationMinutes) { this.durationMinutes = durationMinutes; }

    public static AttendanceSessionBuilder builder() { return new AttendanceSessionBuilder(); }
    public static final class AttendanceSessionBuilder {
        private Instant checkIn;
        private Instant checkOut;
        private Long durationMinutes;
        public AttendanceSessionBuilder checkIn(Instant checkIn) { this.checkIn = checkIn; return this; }
        public AttendanceSessionBuilder checkOut(Instant checkOut) { this.checkOut = checkOut; return this; }
        public AttendanceSessionBuilder durationMinutes(Long durationMinutes) { this.durationMinutes = durationMinutes; return this; }
        public AttendanceSession build() {
            AttendanceSession s = new AttendanceSession();
            s.setCheckIn(checkIn);
            s.setCheckOut(checkOut);
            s.setDurationMinutes(durationMinutes != null ? durationMinutes : 0L);
            return s;
        }
    }
}
