package com.ampliedtech.attendance.controller;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ampliedtech.attendance.dto.request.RegisterUserRequest;
import com.ampliedtech.attendance.dto.request.UpdateUserRequest;
import com.ampliedtech.attendance.dto.response.AttendancePageResponse;
import com.ampliedtech.attendance.dto.response.AttendanceResponse;
import com.ampliedtech.attendance.dto.response.DeleteUserResponse;
import com.ampliedtech.attendance.dto.response.MonthAttendanceResponse;
import com.ampliedtech.attendance.dto.response.OverviewResponse;
import com.ampliedtech.attendance.dto.response.UpdateUserResponse;
import com.ampliedtech.attendance.dto.response.UserResponse;
import com.ampliedtech.attendance.enums.DayStatus;
import com.ampliedtech.attendance.service.AttendanceReportService;
import com.ampliedtech.attendance.service.KeycloakUserService;
import com.ampliedtech.attendance.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final UserService userService;
    private final KeycloakUserService keycloakUserService;

    private final AttendanceReportService attendanceReportService;

    public AdminController(UserService userService, KeycloakUserService keycloakUserService,
            AttendanceReportService attendanceReportService) {
        this.attendanceReportService = attendanceReportService;
        this.userService = userService;
        this.keycloakUserService = keycloakUserService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterUserRequest request) {
        keycloakUserService.registerUser(request);
        return ResponseEntity.ok("User registered successfully");
    }

    @GetMapping("/all-users")
    public ResponseEntity<Page<UserResponse>> getAllUsers(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Positive @Max(value = 100, message = "Size must not exceed 100") int size) {
        Page<UserResponse> dtoPage = userService.getAllUsers(page, size);
        return ResponseEntity.ok(dtoPage);
    }

    @DeleteMapping("/delete/{id}")
    public DeleteUserResponse deleteUser(
            @PathVariable @Positive(message = "User id must be greater than 0") Long id) {
        return userService.deleteUser(id);
    }

    @PatchMapping("/update/{id}")
    public UpdateUserResponse updateUser(
            @PathVariable @Positive(message = "User id must be greater than 0") Long id,
            @Valid @RequestBody UpdateUserRequest request) {
        return userService.updateUser(id, request);
    }

    @GetMapping("/all-attendance")
    public ResponseEntity<Page<AttendanceResponse>> getAllAttendance(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Positive @Max(value = 100, message = "Size must not exceed 100") int size) {
        Page<AttendanceResponse> response = userService.getAllAttendance(page, size);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/overview")
    public OverviewResponse getOverview() {
        return attendanceReportService.getTodayOverview();
    }

    /** Attendance by date range, including absences. Without dates: today. */
    @GetMapping("/attendance")
    public AttendancePageResponse searchAttendance(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) DayStatus status,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return attendanceReportService.search(from, to, status, query, page, size);
    }

    @GetMapping("/users/{id}/attendance")
    public MonthAttendanceResponse getUserAttendance(@PathVariable Long id,
            @RequestParam(required = false) YearMonth month) {
        return attendanceReportService.getMonth(id, month);
    }

    @GetMapping("/users/search")
    public List<UserResponse> searchUsers(@RequestParam String keyword) {
        return userService.searchUsers(keyword);
    }

    @GetMapping("/attendance/search")
    public List<AttendanceResponse> getAttendanceByDate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return userService.getAttendanceByDate(date);
    }
}