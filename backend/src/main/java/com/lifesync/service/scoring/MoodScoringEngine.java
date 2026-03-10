package com.lifesync.service.scoring;

import com.lifesync.exception.NoMoodDataException;
import com.lifesync.exception.ScoringException;
import com.lifesync.model.MoodEntry;
import com.lifesync.model.ScoreResult;
import com.lifesync.model.MoodLevel;
import com.lifesync.repository.MoodEntryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class MoodScoringEngine {

    private final MoodEntryRepository moodEntryRepository;

    public ScoreResult calculateScore(java.util.UUID userId) {
        if (userId == null) throw new IllegalArgumentException("userId must not be null");

        MoodEntry entry = moodEntryRepository.findLatestByUserId(userId)
                .orElseThrow(() -> new NoMoodDataException(userId));

        int baseScore = moodLevelToScore(entry.getMoodLevel());

        int sentimentBoost = 0;
        if (entry.getJournalNote() != null && !entry.getJournalNote().isBlank()) {
            try {
                double sentiment = analyzeSentiment(entry.getJournalNote());
                sentimentBoost = (int) Math.round(sentiment * 15);
            } catch (Exception e) {
                log.warn("Sentiment analysis failed, using base mood score only: {}", e.getMessage());
            }
        }

        int total = Math.max(0, Math.min(100, baseScore + sentimentBoost));

        return ScoreResult.builder()
                .userId(userId)
                .score(total)
                .category(ScoringUtils.toCategory(total))
                .message(moodMessage(entry.getMoodLevel()))
                .breakdown(Map.of("baseScore", baseScore, "sentimentBoost", sentimentBoost))
                .computedAt(java.time.LocalDateTime.now())
                .build();
    }

    public String analyzeMoodPattern(java.util.UUID userId, int days) {
        LocalDate end   = LocalDate.now();
        LocalDate start = end.minusDays(days - 1L);
        List<MoodEntry> entries = moodEntryRepository
                .findByUserIdAndDateBetween(userId, start, end);

        if (entries.size() < 5) return "INSUFFICIENT_DATA";

        double avgScore = entries.stream()
                .mapToInt(e -> moodLevelToScore(e.getMoodLevel()))
                .average().orElse(50);

        double stdDev = standardDeviation(entries.stream()
                .mapToDouble(e -> moodLevelToScore(e.getMoodLevel())).toArray());

        if (stdDev > 25) return "VOLATILE";
        if (avgScore >= 70) return "CONSISTENTLY_POSITIVE";
        if (avgScore <= 35) return "CONSISTENTLY_NEGATIVE";
        return "STABLE";
    }

    private int moodLevelToScore(MoodLevel level) {
        return switch (level) {
            case VERY_HAPPY -> 95;
            case HAPPY      -> 80;
            case GOOD       -> 70;
            case NEUTRAL    -> 55;
            case SAD        -> 35;
            case VERY_SAD   -> 15;
        };
    }

    private double analyzeSentiment(String text) {
        long positiveWords = Arrays.stream(text.toLowerCase().split("\\s+"))
                .filter(w -> List.of("great","amazing","happy","good","excellent","wonderful","fantastic").contains(w))
                .count();
        long negativeWords = Arrays.stream(text.toLowerCase().split("\\s+"))
                .filter(w -> List.of("terrible","awful","bad","sad","hopeless","horrible","worst").contains(w))
                .count();
        return Math.max(-1.0, Math.min(1.0, (positiveWords - negativeWords) * 0.2));
    }

    private String moodMessage(MoodLevel level) {
        return switch (level) {
            case VERY_HAPPY -> "You're feeling great! Spread the positivity.";
            case HAPPY      -> "Good mood today. Keep the momentum going.";
            case GOOD       -> "You're doing well. Log a journal note to reflect.";
            case NEUTRAL    -> "Neutral day. Consider a short mindfulness session.";
            case SAD        -> "Tough day. Reach out to someone or take a walk.";
            case VERY_SAD   -> "You're struggling today. Be kind to yourself.";
        };
    }

    private double standardDeviation(double[] values) {
        double mean = Arrays.stream(values).average().orElse(0);
        double variance = Arrays.stream(values)
                .map(v -> Math.pow(v - mean, 2))
                .average().orElse(0);
        return Math.sqrt(variance);
    }
}
