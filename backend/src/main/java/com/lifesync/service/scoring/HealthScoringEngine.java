package com.lifesync.service.scoring;

import com.lifesync.exception.NoHealthDataException;
import com.lifesync.exception.ScoringException;
import com.lifesync.exception.UserNotFoundException;
import com.lifesync.model.HealthMetrics;
import com.lifesync.model.ScoreResult;
import com.lifesync.repository.HealthMetricsRepository;
import com.lifesync.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class HealthScoringEngine {

    private final HealthMetricsRepository healthMetricsRepository;
    private final UserRepository          userRepository;

    public ScoreResult calculateScore(UUID userId) {
        if (userId == null) throw new IllegalArgumentException("userId must not be null");

        userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        HealthMetrics m = healthMetricsRepository.findLatestByUserId(userId)
                .orElseThrow(() -> new NoHealthDataException(userId));

        try {
            int sleepScore  = scoreSleep(m.getSleepHours().doubleValue());
            int stepsScore  = scoreSteps(m.getStepsPerDay());
            int hrScore     = scoreHeartRate(m.getHeartRateBpm());
            int waterScore  = scoreWater(m.getWaterIntakeLiters().doubleValue());

            int total = (int) Math.round(sleepScore * 0.30 + stepsScore * 0.30
                    + hrScore * 0.20 + waterScore * 0.20);
            total = Math.max(0, Math.min(100, total));

            Map<String, Integer> breakdown = Map.of(
                    "sleepScore",  sleepScore,
                    "stepsScore",  stepsScore,
                    "hrScore",     hrScore,
                    "waterScore",  waterScore);

            return ScoreResult.builder()
                    .userId(userId)
                    .score(total)
                    .category(ScoringUtils.toCategory(total))
                    .message(healthMessage(total))
                    .breakdown(breakdown)
                    .computedAt(java.time.LocalDateTime.now())
                    .build();

        } catch (Exception e) {
            throw new ScoringException("Health scoring failed for user " + userId, e);
        }
    }

    public String calculateTrend(UUID userId, int days) {
        LocalDate end   = LocalDate.now();
        LocalDate start = end.minusDays(days - 1L);
        List<HealthMetrics> data = healthMetricsRepository
                .findByUserIdAndDateBetween(userId, start, end);

        if (data.size() < 3) return "INSUFFICIENT_DATA";

        double[] scores = data.stream()
            .sorted(Comparator.comparing(HealthMetrics::getDate))
            .mapToDouble(hm -> scoreSleep(hm.getSleepHours().doubleValue()) * 0.5
                + scoreSteps(hm.getStepsPerDay()) * 0.5)
            .toArray();

        double slope = ScoringUtils.linearSlope(scores);
        if (slope > 1.5) return "IMPROVING";
        if (slope < -1.5) return "DECLINING";
        return "STABLE";
    }

    private int scoreSleep(double hours) {
        if (hours >= 7.0 && hours <= 9.0) return 100;
        if (hours >= 6.0 && hours < 7.0)  return 75;
        if (hours > 9.0 && hours <= 10.0)  return 75;
        if (hours >= 5.0 && hours < 6.0)  return 50;
        return 25;
    }

    private int scoreSteps(int steps) {
        if (steps >= 10000) return 100;
        if (steps >= 7500)  return 80;
        if (steps >= 5000)  return 60;
        if (steps >= 2500)  return 40;
        return 20;
    }

    private int scoreHeartRate(int bpm) {
        if (bpm == 0) return 0;
        if (bpm >= 60 && bpm <= 80)  return 100;
        if (bpm >= 50 && bpm < 60)   return 80;
        if (bpm > 80 && bpm <= 100)  return 70;
        if (bpm > 100 && bpm <= 120) return 40;
        return 20;
    }

    private int scoreWater(double liters) {
        if (liters >= 2.5) return 100;
        if (liters >= 2.0) return 80;
        if (liters >= 1.5) return 60;
        if (liters >= 1.0) return 40;
        return 20;
    }

    private String healthMessage(int score) {
        if (score >= 85) return "Excellent health habits! Keep it up.";
        if (score >= 70) return "Good health metrics. Minor improvements possible.";
        if (score >= 50) return "Fair health. Focus on sleep and step goals.";
        return "Your health metrics need attention. Start with consistent sleep.";
    }
}
