package com.ampliedtech.attendance.dto.response;

import java.time.LocalDate;
import java.util.List;

import com.ampliedtech.attendance.enums.LeaveType;

public record MyRequestsResponse(
        LocalDate today,
        String timeZone,
        LocalDate earliestDate,
        List<LeaveBalance> balances,
        List<LeaveRequestResponse> leaves,
        List<CorrectionRequestResponse> corrections) {

    /** Days in the current calendar year. allowance and remaining are null for leave without a limit. */
    public record LeaveBalance(LeaveType type, Integer allowance, int approved, int pending, Integer remaining) {
    }
}
