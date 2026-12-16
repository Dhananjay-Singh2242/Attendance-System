package com.ampliedtech.attendance.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** note is required when rejecting */
public record DecisionRequest(
        @NotNull(message = "Choose approve or reject") Boolean approve,
        @Size(max = 500, message = "Keep the note under 500 characters") String note) {
}
