package com.ampliedtech.attendance.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import com.ampliedtech.attendance.dto.response.MonthAttendanceResponse;
import com.ampliedtech.attendance.service.AttendanceReportService;
import com.ampliedtech.attendance.service.AttendanceService;
import com.ampliedtech.attendance.service.UserService;

import java.time.YearMonth;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {
    private final AttendanceService attendanceService;
    private final AttendanceReportService attendanceReportService;
    private final UserService userService;

    public AttendanceController(AttendanceService attendanceService,
            AttendanceReportService attendanceReportService, UserService userService) {
        this.attendanceService = attendanceService;
        this.attendanceReportService = attendanceReportService;
        this.userService = userService;
    }

    /** The signed-in employee's month (default: current) plus today's status. */
    @GetMapping("/me")
    @PreAuthorize("hasRole('USER')")
    public MonthAttendanceResponse myMonth(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) YearMonth month) {
        return attendanceReportService.getMonth(userService.findOrCreateUserByJwt(jwt), month);
    }

    @PostMapping("/check-in")
    public ResponseEntity<?> checkIn(@AuthenticationPrincipal Jwt jwt) {
        attendanceService.checkIn(jwt);
        return ResponseEntity.ok("Check-In successfully");
    }

    @PostMapping("/check-out")
    public ResponseEntity<?> checkOut(@AuthenticationPrincipal Jwt jwt) {
        attendanceService.checkOut(jwt);
        return ResponseEntity.ok("Checked out successfully");
    }
}
