package com.ampliedtech.attendance.dto.response;

import java.util.List;

public record AdminRequestsResponse(
        String timeZone,
        List<LeaveRequestResponse> leaves,
        List<CorrectionRequestResponse> corrections) {
}
