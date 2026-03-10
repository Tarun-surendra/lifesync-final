package com.lifesync.scoring;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.lifesync.model.MoodEntry;
import com.lifesync.model.MoodLevel;
import com.lifesync.model.ScoreResult;
import com.lifesync.repository.MoodEntryRepository;
import com.lifesync.service.SentimentAnalysisService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;
import com.lifesync.exception.NoMoodDataException;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("MoodScoringEngine Tests")
class MoodScoringEngineTest {

    @Mock
    private MoodEntryRepository moodEntryRepository;

    @Mock
    private SentimentAnalysisService sentimentAnalysisService;

    @InjectMocks
    private MoodScoringEngine moodScoringEngine;

    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
    }

    // ─── Score from Mood Level ────────────────────────────────────────────────

    @Nested
    @DisplayName("Mood Level Scoring")
    class MoodLevelScoring {

        @ParameterizedTest(name = "MoodLevel.{0} should map to correct score range")
        @EnumSource(MoodLevel.class)
        @DisplayName("Each MoodLevel should produce a bounded score")
        void eachMoodLevelShouldProduceBoundedScore(MoodLevel level) {
            MoodEntry entry = buildMoodEntry(level, "Feeling okay today", 0.0);

            given(moodEntryRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(entry));
            given(sentimentAnalysisService.analyze(anyString()))
                    .willReturn(0.0); // neutral sentiment

            ScoreResult result = moodScoringEngine.calculateScore(userId);

            assertThat(result.getScore()).isBetween(0, 100);
        }

        @Test
        @DisplayName("VERY_HAPPY mood should produce score >= 85")
        void veryHappyMoodShouldProduceHighScore() {
            MoodEntry happyEntry = buildMoodEntry(MoodLevel.VERY_HAPPY,
                    "Everything is amazing!", 0.9);

            given(moodEntryRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(happyEntry));
            given(sentimentAnalysisService.analyze(anyString())).willReturn(0.9);

            ScoreResult result = moodScoringEngine.calculateScore(userId);

            assertThat(result.getScore()).isGreaterThanOrEqualTo(85);
            assertThat(result.getCategory()).isEqualTo("EXCELLENT");
        }

        @Test
        @DisplayName("VERY_SAD mood should produce score <= 25")
        void verySadMoodShouldProduceLowScore() {
            MoodEntry sadEntry = buildMoodEntry(MoodLevel.VERY_SAD,
                    "Everything feels hopeless today.", -0.9);

            given(moodEntryRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(sadEntry));
            given(sentimentAnalysisService.analyze(anyString())).willReturn(-0.9);

            ScoreResult result = moodScoringEngine.calculateScore(userId);

            assertThat(result.getScore()).isLessThanOrEqualTo(25);
            assertThat(result.getCategory()).isEqualTo("POOR");
        }

        @Test
        @DisplayName("Positive journal note should boost score above base mood level")
        void positiveJournalShouldBoostScore() {
            MoodEntry neutralWithPositiveNote = buildMoodEntry(MoodLevel.NEUTRAL,
                    "Had a great workout and finished my project!", 0.8);

            given(moodEntryRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(neutralWithPositiveNote));
            given(sentimentAnalysisService.analyze(anyString())).willReturn(0.8);

            ScoreResult boostedResult = moodScoringEngine.calculateScore(userId);

            // Now with neutral note
            MoodEntry neutralWithNeutralNote = buildMoodEntry(MoodLevel.NEUTRAL,
                    "Just another day.", 0.0);
            given(moodEntryRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(neutralWithNeutralNote));
            given(sentimentAnalysisService.analyze(anyString())).willReturn(0.0);

            ScoreResult baseResult = moodScoringEngine.calculateScore(userId);

            assertThat(boostedResult.getScore()).isGreaterThan(baseResult.getScore());
        }
    }

    // ─── Sentiment Integration ────────────────────────────────────────────────

    @Nested
    @DisplayName("Sentiment Analysis Integration")
    class SentimentAnalysisIntegration {

        @Test
        @DisplayName("Should call sentiment service when journal note is present")
        void shouldCallSentimentServiceWithJournalNote() {
            String journalNote = "Today was a really challenging but rewarding day.";
            MoodEntry entry = buildMoodEntry(MoodLevel.HAPPY, journalNote, 0.5);

            given(moodEntryRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(entry));
            given(sentimentAnalysisService.analyze(journalNote)).willReturn(0.5);

            moodScoringEngine.calculateScore(userId);

            then(sentimentAnalysisService).should(times(1)).analyze(journalNote);
        }

        @Test
        @DisplayName("Should NOT call sentiment service when journal note is blank")
        void shouldNotCallSentimentServiceWithBlankNote() {
            MoodEntry entryWithoutNote = buildMoodEntry(MoodLevel.HAPPY, "", 0.0);

            given(moodEntryRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(entryWithoutNote));

            moodScoringEngine.calculateScore(userId);

            then(sentimentAnalysisService).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("Should gracefully degrade if sentiment service throws")
        void shouldDegradeGracefullyWhenSentimentServiceFails() {
            String journalNote = "Some note";
            MoodEntry entry = buildMoodEntry(MoodLevel.NEUTRAL, journalNote, 0.0);

            given(moodEntryRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(entry));
            given(sentimentAnalysisService.analyze(anyString()))
                    .willThrow(new RuntimeException("NLP service timeout"));

            // Should not throw, should use base mood level only
            assertThatCode(() -> moodScoringEngine.calculateScore(userId))
                    .doesNotThrowAnyException();
        }
    }

    // ─── 30-Day Mood Patterns ─────────────────────────────────────────────────

    @Nested
    @DisplayName("30-Day Mood Pattern Analysis")
    class MoodPatternAnalysis {

        @Test
        @DisplayName("Should detect consistently positive mood pattern")
        void shouldDetectConsistentlyPositiveMoodPattern() {
            List<MoodEntry> positiveMoods = buildMoodHistory(
                    10, MoodLevel.HAPPY, MoodLevel.VERY_HAPPY, MoodLevel.HAPPY);

            given(moodEntryRepository.findByUserIdAndDateBetween(
                    eq(userId), any(LocalDate.class), any(LocalDate.class)))
                    .willReturn(positiveMoods);

            String pattern = moodScoringEngine.analyzeMoodPattern(userId, 30);

            assertThat(pattern).isEqualTo("CONSISTENTLY_POSITIVE");
        }

        @Test
        @DisplayName("Should detect volatile mood pattern with wide swings")
        void shouldDetectVolatileMoodPattern() {
            List<MoodEntry> volatileMoods = buildAlternatingMoodHistory(10);

            given(moodEntryRepository.findByUserIdAndDateBetween(
                    eq(userId), any(LocalDate.class), any(LocalDate.class)))
                    .willReturn(volatileMoods);

            String pattern = moodScoringEngine.analyzeMoodPattern(userId, 30);

            assertThat(pattern).isEqualTo("VOLATILE");
        }

        @Test
        @DisplayName("Should return INSUFFICIENT_DATA for fewer than 5 entries")
        void shouldReturnInsufficientDataPattern() {
            given(moodEntryRepository.findByUserIdAndDateBetween(
                    eq(userId), any(LocalDate.class), any(LocalDate.class)))
                    .willReturn(List.of(buildMoodEntry(MoodLevel.HAPPY, "", 0.5)));

            String pattern = moodScoringEngine.analyzeMoodPattern(userId, 30);

            assertThat(pattern).isEqualTo("INSUFFICIENT_DATA");
        }
    }

    // ─── Error Cases ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Error Cases")
    class ErrorCases {

        @Test
        @DisplayName("Should throw NoMoodDataException when no entry found")
        void shouldThrowWhenNoMoodData() {
            given(moodEntryRepository.findLatestByUserId(userId))
                    .willReturn(Optional.empty());

            assertThatThrownBy(() -> moodScoringEngine.calculateScore(userId))
                    .isInstanceOf(NoMoodDataException.class)
                    .hasMessageContaining(userId.toString());
        }

        @Test
        @DisplayName("Null userId should throw IllegalArgumentException")
        void shouldThrowForNullUserId() {
            assertThatThrownBy(() -> moodScoringEngine.calculateScore(null))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private MoodEntry buildMoodEntry(MoodLevel level, String journalNote, double sentimentScore) {
        return MoodEntry.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .moodLevel(level)
                .journalNote(journalNote)
                .sentimentScore(sentimentScore)
                .recordedAt(LocalDateTime.now())
                .build();
    }

    private List<MoodEntry> buildMoodHistory(int count, MoodLevel... levels) {
        // Cycle through levels to create history
        return java.util.stream.IntStream.range(0, count)
                .mapToObj(i -> buildMoodEntry(
                        levels[i % levels.length],
                        "",
                        0.5))
                .collect(java.util.stream.Collectors.toList());
    }

    private List<MoodEntry> buildAlternatingMoodHistory(int count) {
        MoodLevel[] alternating = {MoodLevel.VERY_HAPPY, MoodLevel.VERY_SAD};
        return java.util.stream.IntStream.range(0, count)
                .mapToObj(i -> buildMoodEntry(alternating[i % 2], "", i % 2 == 0 ? 0.9 : -0.9))
                .collect(java.util.stream.Collectors.toList());
    }
}
