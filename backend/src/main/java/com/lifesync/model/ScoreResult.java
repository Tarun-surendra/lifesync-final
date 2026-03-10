package com.lifesync.model;

import lombok.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class ScoreResult {
    private UUID userId;
    private int score;
    private String category;
    private String message;
    private Map<String, Integer> breakdown;
    private LocalDateTime computedAt;
}
