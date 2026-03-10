package com.lifesync.dto;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import java.math.BigDecimal;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class HealthMetricsResponse {
    private UUID      id;
    private LocalDate date;
    private BigDecimal    sleepHours;
    private Integer   stepsPerDay;
    private Integer   heartRateBpm;
    private BigDecimal    waterIntakeLiters;
    private LocalDateTime createdAt;
}
