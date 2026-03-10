package com.lifesync.scoring;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.lifesync.service.scoring.ProductivityScoringEngine;

import com.lifesync.model.ProductivityMetrics;
import com.lifesync.model.ScoreResult;
import com.lifesync.model.Task;
import com.lifesync.model.TaskStatus;
import com.lifesync.repository.ProductivityMetricsRepository;
import com.lifesync.repository.TaskRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductivityScoringEngine Tests")
class ProductivityScoringEngineTest {

    @Mock
    private ProductivityMetricsRepository productivityMetricsRepository;

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private ProductivityScoringEngine productivityScoringEngine;

    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
    }

    // ─── Task Completion Score ────────────────────────────────────────────────

    @Nested
    @DisplayName("Task Completion Scoring")
    class TaskCompletionScoring {

        @Test
        @DisplayName("Should score 100 when all tasks completed on time")
        void shouldScoreMaxWhenAllTasksCompletedOnTime() {
            List<Task> tasks = List.of(
                    buildTask(TaskStatus.COMPLETED, false),
                    buildTask(TaskStatus.COMPLETED, false),
                    buildTask(TaskStatus.COMPLETED, false)
            );

            given(taskRepository.findByUserIdAndDateRange(eq(userId), any(), any()))
                    .willReturn(tasks);
            given(productivityMetricsRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(buildProductivityMetrics(480, 3)));

            ScoreResult result = productivityScoringEngine.calculateScore(userId);

            assertThat(result.getScore()).isGreaterThanOrEqualTo(90);
            assertThat(result.getCategory()).isIn("EXCELLENT", "GOOD");
        }

        @Test
        @DisplayName("Should penalize score when tasks are overdue")
        void shouldPenalizeScoreForOverdueTasks() {
            List<Task> tasksWithOverdue = List.of(
                    buildTask(TaskStatus.COMPLETED, false),
                    buildTask(TaskStatus.OVERDUE, true),
                    buildTask(TaskStatus.OVERDUE, true)
            );

            given(taskRepository.findByUserIdAndDateRange(eq(userId), any(), any()))
                    .willReturn(tasksWithOverdue);
            given(productivityMetricsRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(buildProductivityMetrics(300, 1)));

            ScoreResult result = productivityScoringEngine.calculateScore(userId);

            // 1 of 3 completed = ~33%, should be POOR or FAIR
            assertThat(result.getScore()).isLessThan(60);
            assertThat(result.getCategory()).isIn("POOR", "FAIR");
        }

        @Test
        @DisplayName("Should return neutral score when no tasks exist")
        void shouldReturnNeutralScoreWithNoTasks() {
            given(taskRepository.findByUserIdAndDateRange(eq(userId), any(), any()))
                    .willReturn(Collections.emptyList());
            given(productivityMetricsRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(buildProductivityMetrics(240, 0)));

            ScoreResult result = productivityScoringEngine.calculateScore(userId);

            // No tasks = neutral, not penalized
            assertThat(result.getScore()).isBetween(40, 70);
            assertThat(result.getMessage()).contains("no tasks");
        }

        @ParameterizedTest(name = "Focus time {0}min → category {1}")
        @CsvSource({
                "60,   POOR",
                "120,  FAIR",
                "240,  GOOD",
                "360,  GOOD",
                "480,  EXCELLENT"
        })
        @DisplayName("Should map focus time in minutes to correct category")
        void shouldMapFocusTimeToCategory(int focusMinutes, String expectedCategory) {
            given(taskRepository.findByUserIdAndDateRange(eq(userId), any(), any()))
                    .willReturn(List.of(buildTask(TaskStatus.COMPLETED, false)));
            given(productivityMetricsRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(buildProductivityMetrics(focusMinutes, 1)));

            ScoreResult result = productivityScoringEngine.calculateScore(userId);

            assertThat(result.getCategory()).isEqualTo(expectedCategory);
        }
    }

    // ─── Focus Session Analysis ───────────────────────────────────────────────

    @Nested
    @DisplayName("Focus Session Analysis")
    class FocusSessionAnalysis {

        @Test
        @DisplayName("Should calculate correct focus score from deep work sessions")
        void shouldCalculateFocusScoreFromDeepWork() {
            ProductivityMetrics metrics = buildProductivityMetrics(480, 5);
            metrics.setDeepWorkSessions(4);
            metrics.setDistractionsCount(2);

            given(productivityMetricsRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(metrics));
            given(taskRepository.findByUserIdAndDateRange(eq(userId), any(), any()))
                    .willReturn(List.of(buildTask(TaskStatus.COMPLETED, false)));

            ScoreResult result = productivityScoringEngine.calculateScore(userId);

            assertThat(result.getBreakdown()).containsKey("focusScore");
            assertThat(result.getBreakdown().get("focusScore")).isInstanceOf(Integer.class);
        }

        @Test
        @DisplayName("Should heavily penalize score with many distractions")
        void shouldPenalizeForManyDistractions() {
            ProductivityMetrics highDistraction = buildProductivityMetrics(480, 5);
            highDistraction.setDeepWorkSessions(1);
            highDistraction.setDistractionsCount(50);

            ProductivityMetrics lowDistraction = buildProductivityMetrics(480, 5);
            lowDistraction.setDeepWorkSessions(4);
            lowDistraction.setDistractionsCount(2);

            // Score high distraction
            given(productivityMetricsRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(highDistraction));
            given(taskRepository.findByUserIdAndDateRange(eq(userId), any(), any()))
                    .willReturn(List.of(buildTask(TaskStatus.COMPLETED, false)));

            ScoreResult highDistractionResult = productivityScoringEngine.calculateScore(userId);

            // Score low distraction
            given(productivityMetricsRepository.findLatestByUserId(userId))
                    .willReturn(Optional.of(lowDistraction));

            ScoreResult lowDistractionResult = productivityScoringEngine.calculateScore(userId);

            assertThat(lowDistractionResult.getScore())
                    .isGreaterThan(highDistractionResult.getScore());
        }
    }

    // ─── Weekly Aggregation ───────────────────────────────────────────────────

    @Nested
    @DisplayName("Weekly Score Aggregation")
    class WeeklyScoreAggregation {

        @Test
        @DisplayName("Should return weekly average score across 7 days")
        void shouldReturnWeeklyAverageScore() {
            List<ProductivityMetrics> weeklyMetrics = List.of(
                    buildProductivityMetrics(480, 5),
                    buildProductivityMetrics(360, 4),
                    buildProductivityMetrics(300, 3),
                    buildProductivityMetrics(420, 4),
                    buildProductivityMetrics(480, 5),
                    buildProductivityMetrics(240, 2),
                    buildProductivityMetrics(400, 4)
            );

            given(productivityMetricsRepository.findByUserIdAndDateBetween(
                    eq(userId), any(LocalDate.class), any(LocalDate.class)))
                    .willReturn(weeklyMetrics);

            double weeklyAverage = productivityScoringEngine.calculateWeeklyAverage(userId);

            assertThat(weeklyAverage).isBetween(0.0, 100.0);
        }

        @Test
        @DisplayName("Should return 0.0 weekly average when no metrics found")
        void shouldReturnZeroAverageWhenNoData() {
            given(productivityMetricsRepository.findByUserIdAndDateBetween(
                    eq(userId), any(LocalDate.class), any(LocalDate.class)))
                    .willReturn(Collections.emptyList());

            double weeklyAverage = productivityScoringEngine.calculateWeeklyAverage(userId);

            assertThat(weeklyAverage).isEqualTo(0.0);
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private Task buildTask(TaskStatus status, boolean overdue) {
        return Task.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .title("Test Task")
                .status(status)
                .overdue(overdue)
                .dueDate(overdue
                        ? LocalDateTime.now().minusDays(1)
                        : LocalDateTime.now().plusDays(1))
                .build();
    }

    private ProductivityMetrics buildProductivityMetrics(int focusMinutes, int tasksCompleted) {
        return ProductivityMetrics.builder()
                .userId(userId)
                .focusTimeMinutes(focusMinutes)
                .tasksCompleted(tasksCompleted)
                .deepWorkSessions(focusMinutes / 120)
                .distractionsCount(5)
                .date(LocalDate.now())
                .build();
    }
}
