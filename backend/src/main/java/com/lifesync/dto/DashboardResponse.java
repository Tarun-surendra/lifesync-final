package com.lifesync.dto;

import lombok.*;

import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class DashboardResponse {
    private Integer healthScore;
    private Integer productivityScore;
    private Integer moodScore;
    private Integer overallScore;

    private String healthCategory;
    private String productivityCategory;
    private String moodCategory;

    private String healthTrend;
    private String productivityTrend;
    private String moodTrend;

    private String        topInsight;
    private LocalDateTime lastUpdated;
}
