package com.lifesync.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;
import java.math.BigDecimal;

@Entity
@Table(name = "mood_entries")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class MoodEntry {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "mood_level", nullable = false)
    private MoodLevel moodLevel;

    @Column(name = "journal_note", columnDefinition = "TEXT")
    private String journalNote;

    @Column(name = "sentiment_score", precision = 4, scale = 3)
    private BigDecimal sentimentScore;

    @Column(name = "recorded_at")
    private LocalDateTime recordedAt;
}
