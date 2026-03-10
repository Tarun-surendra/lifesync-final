package com.lifesync.service.impl;

import com.lifesync.dto.*;
import com.lifesync.model.*;
import com.lifesync.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class HealthMetricsService {

    private final HealthMetricsRepository healthMetricsRepository;

    @Transactional
    public HealthMetricsResponse logMetrics(UUID userId, LogHealthMetricsRequest req) {
        LocalDate date = req.getDate() != null ? req.getDate() : LocalDate.now();

        // Upsert: one record per user per day
        HealthMetrics metrics = healthMetricsRepository
                .findByUserIdAndDate(userId, date)
                .orElse(HealthMetrics.builder().userId(userId).date(date).build());

        metrics.setSleepHours(req.getSleepHours());
        metrics.setStepsPerDay(req.getStepsPerDay());
        metrics.setHeartRateBpm(req.getHeartRateBpm());
        metrics.setWaterIntakeLiters(req.getWaterIntakeLiters());

        HealthMetrics saved = healthMetricsRepository.save(metrics);
        return toResponse(saved);
    }

    public java.util.Optional<HealthMetricsResponse> getTodayMetrics(UUID userId) {
        return healthMetricsRepository
                .findByUserIdAndDate(userId, LocalDate.now())
                .map(this::toResponse);
    }

    public Page<HealthMetricsResponse> getHistory(UUID userId, Pageable pageable) {
        return healthMetricsRepository
                .findByUserIdOrderByDateDesc(userId, pageable)
                .map(this::toResponse);
    }

    private HealthMetricsResponse toResponse(HealthMetrics m) {
        return HealthMetricsResponse.builder()
                .id(m.getId()).date(m.getDate())
                .sleepHours(m.getSleepHours()).stepsPerDay(m.getStepsPerDay())
                .heartRateBpm(m.getHeartRateBpm())
                .waterIntakeLiters(m.getWaterIntakeLiters())
                .createdAt(m.getCreatedAt())
                .build();
    }
}
