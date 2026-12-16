package com.ampliedtech.attendance.dto.request;

import java.time.LocalDate;

import com.ampliedtech.attendance.enums.LeaveType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SubmitLeaveRequest(
        @NotNull(message = "Choose a leave type") LeaveType type,
        @NotNull(message = "Choose a first day") LocalDate from,
        @NotNull(message = "Choose a last day") LocalDate to,
        @NotBlank(message = "Give a reason") @Size(max = 500, message = "Keep the reason under 500 characters") String reason) {
}
