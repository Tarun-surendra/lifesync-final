package com.lifesync.service.scoring;

import com.lifesync.exception.NoProductivityDataException;
import com.lifesync.model.ProductivityMetrics;
import com.lifesync.model.ScoreResult;
import com.lifesync.model.Task;
import com.lifesync.model.TaskStatus;
import com.lifesync.repository.ProductivityMetricsRepository;
import com.lifesync.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductivityScoringEngine {

    private final ProductivityMetricsRepository productivityMetricsRepository;
    private final TaskRepository                taskRepository;

    public ScoreResult calculateScore(java.util.UUID userId) {
        if (userId == null) throw new IllegalArgumentException("userId must not be null");

        ProductivityMetrics m = productivityMetricsRepository.findLatestByUserId(userId)
                .orElseThrow(() -> new NoProductivityDataException(userId));

        java.time.LocalDateTime end   = java.time.LocalDateTime.now();
        java.time.LocalDateTime start = end.minusDays(1);
        List<Task> tasks = taskRepository.findByUserIdAndDateRange(userId, start, end);

        int focusScore      = scoreFocusTime(m.getFocusTimeMinutes());
        int taskScore       = scoreTaskCompletion(tasks);
        int deepWorkScore   = scoreDeepWork(m.getDeepWorkSessions());
        int distractScore   = scoreDistractions(m.getDistractionsCount());

        int total = (int) Math.round(focusScore * 0.35 + taskScore * 0.30
                + deepWorkScore * 0.20 + distractScore * 0.15);
        total = Math.max(0, Math.min(100, total));

        String category = ScoringUtils.toCategory(total);
        String message  = tasks.isEmpty()
                ? "No tasks logged today — add tasks to improve your score. Focus time was " + describeCategory(category) + "."
                : productivityMessage(total);

        return ScoreResult.builder()
                .userId(userId)
                .score(total)
                .category(category)
                .message(message)
                .breakdown(java.util.Map.of("focusScore", focusScore, "taskScore", taskScore,
                        "deepWorkScore", deepWorkScore, "distractScore", distractScore))
                .computedAt(java.time.LocalDateTime.now())
                .build();
    }

    public double calculateWeeklyAverage(java.util.UUID userId) {
        LocalDate end   = LocalDate.now();
        LocalDate start = end.minusDays(6);
        java.util.List<ProductivityMetrics> week = productivityMetricsRepository
                .findByUserIdAndDateBetween(userId, start, end);

        if (week.isEmpty()) return 0.0;
        return week.stream()
                .mapToInt(m -> scoreFocusTime(m.getFocusTimeMinutes()))
                .average()
                .orElse(0.0);
    }

    private int scoreFocusTime(int minutes) {
        if (minutes >= 480) return 100;
        if (minutes >= 360) return 85;
        if (minutes >= 240) return 70;
        if (minutes >= 120) return 50;
        return 25;
    }

    private int scoreTaskCompletion(java.util.List<Task> tasks) {
        if (tasks.isEmpty()) return 55;
        long completed = tasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        double ratio = (double) completed / tasks.size();
        return (int) Math.round(ratio * 100);
    }

    private int scoreDeepWork(int sessions) {
        if (sessions >= 4) return 100;
        if (sessions >= 3) return 80;
        if (sessions >= 2) return 60;
        if (sessions >= 1) return 40;
        return 10;
    }

    private int scoreDistractions(int count) {
        if (count <= 3)  return 100;
        if (count <= 10) return 75;
        if (count <= 20) return 50;
        if (count <= 40) return 25;
        return 5;
    }

    private String describeCategory(String cat) {
        return switch (cat) {
            case "EXCELLENT" -> "excellent";
            case "GOOD"      -> "good";
            case "FAIR"      -> "fair";
            default          -> "poor";
        };
    }

    private String productivityMessage(int score) {
        if (score >= 85) return "Outstanding productivity today!";
        if (score >= 70) return "Good work. Try to reduce distractions tomorrow.";
        if (score >= 50) return "Moderate day. Schedule dedicated deep work blocks.";
        return "Productivity needs improvement. Plan tomorrow in advance.";
    }
}
