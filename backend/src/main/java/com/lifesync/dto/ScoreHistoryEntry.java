package com.lifesync.dto;

import lombok.*;

import java.time.LocalDate;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ScoreHistoryEntry {
    private LocalDate date;
    private Integer   score;
    private String    category;
}
