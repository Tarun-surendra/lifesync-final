package com.lifesync.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "productivity_metrics")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class ProductivityMetrics {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private LocalDate date;

    @Column(name = "focus_time_minutes")
    @Builder.Default
    private Integer focusTimeMinutes = 0;

    @Column(name = "tasks_completed")
    @Builder.Default
    private Integer tasksCompleted = 0;

    @Column(name = "deep_work_sessions")
    @Builder.Default
    private Integer deepWorkSessions = 0;

    @Column(name = "distractions_count")
    @Builder.Default
    private Integer distractionsCount = 0;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
