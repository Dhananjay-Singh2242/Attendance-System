package com.ampliedtech.attendance.dto.request;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Times are office time. */
public record SubmitCorrectionRequest(
        @NotNull(message = "Choose a date") LocalDate date,
        @NotEmpty(message = "Add at least one session") @Size(max = 20, message = "Add at most 20 sessions") @Valid List<@NotNull Session> sessions,
        @NotBlank(message = "Give a reason") @Size(max = 500, message = "Keep the reason under 500 characters") String reason) {

    public record Session(
            @NotNull(message = "Fill in every check-in time") LocalTime checkIn,
            @NotNull(message = "Fill in every check-out time") LocalTime checkOut) {
    }
}
