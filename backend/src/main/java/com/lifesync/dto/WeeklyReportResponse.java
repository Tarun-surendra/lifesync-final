package com.lifesync.dto;

import lombok.*;

import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class WeeklyReportResponse {
    private WeeklyReportPeriod     period;
    private List<DailyScoreEntry>  dailyScores;
    private Double averageHealthScore;
    private Double averageProductivityScore;
    private Double averageMoodScore;
    private Double averageOverallScore;
    private List<WeeklyInsight>    insights;
}
