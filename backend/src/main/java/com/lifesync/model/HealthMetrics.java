package com.lifesync.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import java.math.BigDecimal;

@Entity
@Table(name = "health_metrics")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class HealthMetrics {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private LocalDate date;

    @Column(name = "sleep_hours", precision = 4, scale = 2)
    @Builder.Default
    private BigDecimal sleepHours = BigDecimal.ZERO;

    @Column(name = "steps_per_day")
    @Builder.Default
    private Integer stepsPerDay = 0;

    @Column(name = "heart_rate_bpm")
    @Builder.Default
    private Integer heartRateBpm = 0;

    @Column(name = "water_intake_liters", precision = 4, scale = 2)
    @Builder.Default
    private BigDecimal waterIntakeLiters = BigDecimal.ZERO;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
