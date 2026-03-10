package com.lifesync.dto;

import lombok.*;

import java.time.LocalDate;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class DailyScoreEntry {
    private LocalDate date;
    private Integer   healthScore;
    private Integer   productivityScore;
    private Integer   moodScore;
    private Integer   overallScore;
}
