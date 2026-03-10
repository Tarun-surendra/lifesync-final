package com.lifesync.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class LogProductivityMetricsRequest {
    @NotNull @Min(0) @Max(1440)
    private Integer focusTimeMinutes;

    @NotNull @Min(0)
    private Integer tasksCompleted;

    @NotNull @Min(0)
    private Integer deepWorkSessions;

    @NotNull @Min(0)
    private Integer distractionsCount;

    private LocalDate date;
}
