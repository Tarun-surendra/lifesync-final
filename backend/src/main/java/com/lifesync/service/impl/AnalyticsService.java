package com.lifesync.service.impl;

import com.lifesync.dto.*;
import com.lifesync.model.*;
import com.lifesync.repository.*;
import com.lifesync.service.scoring.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnalyticsService {

    private final HealthScoringEngine       healthEngine;
    private final ProductivityScoringEngine productivityEngine;
    private final MoodScoringEngine         moodEngine;
    private final ScoreHistoryRepository    scoreHistoryRepository;
    private final HealthMetricsRepository   healthMetricsRepository;
    private final ProductivityMetricsRepository productivityMetricsRepository;
    private final MoodEntryRepository       moodEntryRepository;

    @Cacheable(value = "dashboard", key = "#userId")
    public DashboardResponse getDashboard(UUID userId) {
        ScoreResult health       = safeScore(() -> healthEngine.calculateScore(userId));
        ScoreResult productivity = safeScore(() -> productivityEngine.calculateScore(userId));
        ScoreResult mood         = safeScore(() -> moodEngine.calculateScore(userId));

        int overall = (int) Math.round(
                health.getScore() * 0.35 + productivity.getScore() * 0.35 + mood.getScore() * 0.30);

        String healthTrend       = healthEngine.calculateTrend(userId, 7);
        String productivityTrend = "STABLE";  // wired to engine in full impl
        String moodTrend         = moodEngine.analyzeMoodPattern(userId, 7);

        // Persist scores
        persistScore(userId, "HEALTH",       health);
        persistScore(userId, "PRODUCTIVITY", productivity);
        persistScore(userId, "MOOD",         mood);

        return DashboardResponse.builder()
                .healthScore(health.getScore())
                .productivityScore(productivity.getScore())
                .moodScore(mood.getScore())
                .overallScore(overall)
                .healthCategory(health.getCategory())
                .productivityCategory(productivity.getCategory())
                .moodCategory(mood.getCategory())
                .healthTrend(healthTrend)
                .productivityTrend(productivityTrend)
                .moodTrend(moodTrend)
                .topInsight(deriveTopInsight(health, productivity, mood))
                .lastUpdated(LocalDateTime.now())
                .build();
    }

    public WeeklyReportResponse getWeeklyReport(UUID userId, LocalDate start, LocalDate end) {
        if (start == null) start = LocalDate.now().minusDays(6);
        if (end   == null) end   = LocalDate.now();

        if (start.isAfter(end)) throw new IllegalArgumentException("startDate must be before endDate");

        List<DailyScoreEntry> daily = buildDailyScores(userId, start, end);

        double avgHealth = daily.stream()
                .mapToInt(DailyScoreEntry::getHealthScore).average().orElse(0);
        double avgProd   = daily.stream()
                .mapToInt(DailyScoreEntry::getProductivityScore).average().orElse(0);
        double avgMood   = daily.stream()
                .mapToInt(DailyScoreEntry::getMoodScore).average().orElse(0);
        double avgOverall= daily.stream()
                .mapToInt(DailyScoreEntry::getOverallScore).average().orElse(0);

        return WeeklyReportResponse.builder()
                .period(new WeeklyReportPeriod(start, end))
                .dailyScores(daily)
                .averageHealthScore(avgHealth)
                .averageProductivityScore(avgProd)
                .averageMoodScore(avgMood)
                .averageOverallScore(avgOverall)
                .insights(generateInsights(avgHealth, avgProd, avgMood))
                .build();
    }

    public RecommendationsResponse getRecommendations(UUID userId) {
        ScoreResult health       = safeScore(() -> healthEngine.calculateScore(userId));
        ScoreResult productivity = safeScore(() -> productivityEngine.calculateScore(userId));
        ScoreResult mood         = safeScore(() -> moodEngine.calculateScore(userId));

        List<Recommendation> recs = new ArrayList<>();
        if (health.getScore() < 70)       recs.addAll(healthRecommendations(health));
        if (productivity.getScore() < 70)  recs.addAll(productivityRecommendations(productivity));
        if (mood.getScore() < 70)          recs.addAll(moodRecommendations(mood));

        recs.sort(Comparator.comparing((Recommendation r) -> r.getPriority()).reversed());

        return RecommendationsResponse.builder()
                .recommendations(recs)
                .generatedAt(LocalDateTime.now())
                .build();
    }

    public Page<ScoreHistoryEntry> getScoreHistory(UUID userId, String category, Pageable pageable) {
        if (pageable.getPageSize() > 100) {
            throw new IllegalArgumentException("Page size cannot exceed 100");
        }
        return scoreHistoryRepository
                .findByUserIdAndCategoryOrderByComputedAtDesc(userId, category.toUpperCase(), pageable)
                .map(sh -> ScoreHistoryEntry.builder()
                        .date(sh.getComputedAt().toLocalDate())
                        .score(sh.getScore())
                        .category(sh.getScoreCategory())
                        .build());
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private ScoreResult safeScore(java.util.function.Supplier<ScoreResult> fn) {
        try {
            return fn.get();
        } catch (Exception e) {
            log.warn("Scoring failed, returning zero score: {}", e.getMessage());
            return ScoreResult.builder().score(0).category("POOR")
                    .message("Data unavailable").breakdown(Map.of())
                    .computedAt(LocalDateTime.now()).build();
        }
    }

    private void persistScore(UUID userId, String category, ScoreResult result) {
        scoreHistoryRepository.save(ScoreHistory.builder()
                .userId(userId).category(category)
                .score(result.getScore()).scoreCategory(result.getCategory())
                .computedAt(LocalDateTime.now()).build());
    }

    private List<DailyScoreEntry> buildDailyScores(UUID userId, LocalDate start, LocalDate end) {
        List<DailyScoreEntry> entries = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            int h = 50, p = 50, m = 50;
            entries.add(DailyScoreEntry.builder()
                    .date(d).healthScore(h).productivityScore(p).moodScore(m)
                    .overallScore((int)Math.round(h*0.35 + p*0.35 + m*0.30))
                    .build());
        }
        return entries;
    }

    private String deriveTopInsight(ScoreResult h, ScoreResult p, ScoreResult m) {
        int min = Math.min(h.getScore(), Math.min(p.getScore(), m.getScore()));
        if (min == h.getScore()) return "Focus on improving your health habits first.";
        if (min == p.getScore()) return "Your productivity has the most room to grow.";
        return "Your mood is dragging your overall score — try journaling.";
    }

    private List<WeeklyInsight> generateInsights(double h, double p, double m) {
        List<WeeklyInsight> insights = new ArrayList<>();
        if (h < 60) insights.add(new WeeklyInsight("HEALTH",       "Sleep consistency needs improvement."));
        if (p < 60) insights.add(new WeeklyInsight("PRODUCTIVITY",  "Try time-blocking deep work sessions."));
        if (m < 60) insights.add(new WeeklyInsight("MOOD",          "Daily journaling can improve mood scores."));
        if (insights.isEmpty()) insights.add(new WeeklyInsight("GENERAL", "Great week overall! Maintain your habits."));
        return insights;
    }

    private List<Recommendation> healthRecommendations(ScoreResult score) {
        return List.of(Recommendation.builder()
                .id(UUID.randomUUID()).category("HEALTH").priority("HIGH")
                .action("Aim for 7-8 hours of sleep tonight")
                .rationale("Your health score of " + score.getScore() + " suggests sleep is a key area to improve.")
                .estimatedImpact(20).build());
    }

    private List<Recommendation> productivityRecommendations(ScoreResult score) {
        return List.of(Recommendation.builder()
                .id(UUID.randomUUID()).category("PRODUCTIVITY").priority("MEDIUM")
                .action("Schedule 2 deep work blocks of 90 minutes tomorrow")
                .rationale("Structured focus time has the highest impact on your productivity score.")
                .estimatedImpact(15).build());
    }

    private List<Recommendation> moodRecommendations(ScoreResult score) {
        return List.of(Recommendation.builder()
                .id(UUID.randomUUID()).category("MOOD").priority("MEDIUM")
                .action("Write a 5-minute gratitude journal entry before bed")
                .rationale("Positive journaling consistently boosts mood scores by 10-15 points.")
                .estimatedImpact(12).build());
    }
}
