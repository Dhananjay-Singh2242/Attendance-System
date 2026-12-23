package com.ampliedtech.attendance.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ampliedtech.attendance.dto.response.MonthAttendanceResponse.Summary;
import com.ampliedtech.attendance.dto.response.MonthlyReportResponse;
import com.ampliedtech.attendance.enums.DayStatus;
import com.ampliedtech.attendance.service.AttendanceReportService;
import com.ampliedtech.attendance.util.Csv;
import com.ampliedtech.attendance.util.WorkCalendar;

@RestController
@RequestMapping("/api/admin")
public class AdminReportController {
    private static final MediaType CSV = new MediaType("text", "csv", StandardCharsets.UTF_8);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final AttendanceReportService attendanceReportService;
    private final ZoneId zone;

    public AdminReportController(AttendanceReportService attendanceReportService, WorkCalendar calendar) {
        this.attendanceReportService = attendanceReportService;
        this.zone = calendar.zone();
    }

    @GetMapping("/reports/monthly")
    public MonthlyReportResponse getMonthlyReport(@RequestParam(required = false) YearMonth month) {
        return attendanceReportService.getMonthlyReport(month);
    }

    @GetMapping("/reports/monthly/export")
    public ResponseEntity<String> exportMonthlyReport(@RequestParam(required = false) YearMonth month) {
        MonthlyReportResponse report = attendanceReportService.getMonthlyReport(month);
        List<List<Object>> rows = report.employees().stream().map(row -> {
            Summary summary = row.summary();
            return List.<Object>of(row.name(), row.email(), summary.present(), summary.halfDay(), summary.absent(),
                    summary.onLeave(), summary.missedCheckout(), hours(summary.totalMinutes()));
        }).toList();
        return file("attendance-report-" + report.month() + ".csv", Csv.of(
                List.of("Employee", "Email", "Present", "Half days", "Absent", "On leave", "Missed check-outs", "Total hours"),
                rows));
    }

    /** Same filters as the attendance list, without paging. */
    @GetMapping("/attendance/export")
    public ResponseEntity<String> exportAttendance(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) DayStatus status,
            @RequestParam(required = false) String query) {
        List<List<Object>> rows = attendanceReportService.findAll(from, to, status, query).stream()
                .map(row -> Arrays.<Object>asList(row.name(), row.email(), row.day().date(), label(row.day().status()),
                        time(row.day().firstCheckIn()), time(row.day().lastCheckOut()),
                        row.day().sessions().isEmpty() ? null : hours(row.day().workedMinutes())))
                .toList();
        return file("attendance.csv",
                Csv.of(List.of("Employee", "Email", "Date", "Status", "First in", "Last out", "Hours"), rows));
    }

    private static ResponseEntity<String> file(String name, String csv) {
        return ResponseEntity.ok()
                .contentType(CSV)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(name).build().toString())
                .body(csv);
    }

    private String time(Instant instant) {
        return instant != null ? TIME.format(instant.atZone(zone)) : null;
    }

    private static BigDecimal hours(long minutes) {
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    private static String label(DayStatus status) {
        return switch (status) {
            case NOT_IN -> "Not in yet";
            case WORKING -> "Working";
            case CHECKED_OUT -> "Checked out";
            case PRESENT -> "Present";
            case HALF_DAY -> "Half day";
            case ABSENT -> "Absent";
            case ON_LEAVE -> "On leave";
            case MISSED_CHECKOUT -> "Missed check-out";
        };
    }
}
