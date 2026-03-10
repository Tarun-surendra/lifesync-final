package com.lifesync.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;
import java.math.BigDecimal;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class LogHealthMetricsRequest {
    @NotNull @DecimalMin("0.0") @DecimalMax("24.0")
    private BigDecimal sleepHours;

    @NotNull @Min(0) @Max(100000)
    private Integer stepsPerDay;

    @NotNull @Min(30) @Max(220)
    private Integer heartRateBpm;

    @NotNull @DecimalMin("0.0") @DecimalMax("20.0")
    private BigDecimal waterIntakeLiters;

    private LocalDate date;
}
