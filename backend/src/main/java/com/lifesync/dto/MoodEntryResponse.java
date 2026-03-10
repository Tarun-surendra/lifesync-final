package com.lifesync.dto;

import com.lifesync.model.MoodLevel;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;
import java.math.BigDecimal;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class MoodEntryResponse {
    private UUID          id;
    private MoodLevel     moodLevel;
    private String        journalNote;
    private BigDecimal    sentimentScore;
    private LocalDateTime recordedAt;
}
