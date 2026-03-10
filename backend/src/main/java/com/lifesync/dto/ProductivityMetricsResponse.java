package com.lifesync.dto;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ProductivityMetricsResponse {
    private UUID      id;
    private LocalDate date;
    private Integer   focusTimeMinutes;
    private Integer   tasksCompleted;
    private Integer   deepWorkSessions;
    private Integer   distractionsCount;
    private LocalDateTime createdAt;
}
