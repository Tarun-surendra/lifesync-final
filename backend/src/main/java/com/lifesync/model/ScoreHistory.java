package com.lifesync.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "score_history")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class ScoreHistory {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private Integer score;

    @Column(name = "score_category", nullable = false)
    private String scoreCategory;

    @Column(name = "computed_at")
    private LocalDateTime computedAt;
}
