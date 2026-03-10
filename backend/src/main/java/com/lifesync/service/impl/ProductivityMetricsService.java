package com.lifesync.service.impl;

import com.lifesync.dto.LogProductivityMetricsRequest;
import com.lifesync.dto.ProductivityMetricsResponse;
import com.lifesync.model.ProductivityMetrics;
import com.lifesync.repository.ProductivityMetricsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductivityMetricsService {

    private final ProductivityMetricsRepository productivityMetricsRepository;

    @Transactional
    public ProductivityMetricsResponse logMetrics(UUID userId, LogProductivityMetricsRequest req) {
        LocalDate date = req.getDate() != null ? req.getDate() : LocalDate.now();

        ProductivityMetrics metrics = productivityMetricsRepository
                .findByUserIdAndDate(userId, date)
                .orElse(ProductivityMetrics.builder().userId(userId).date(date).build());

        metrics.setFocusTimeMinutes(req.getFocusTimeMinutes());
        metrics.setTasksCompleted(req.getTasksCompleted());
        metrics.setDeepWorkSessions(req.getDeepWorkSessions());
        metrics.setDistractionsCount(req.getDistractionsCount());

        return toResponse(productivityMetricsRepository.save(metrics));
    }

    public Optional<ProductivityMetricsResponse> getTodayMetrics(UUID userId) {
        return productivityMetricsRepository
                .findByUserIdAndDate(userId, LocalDate.now())
                .map(this::toResponse);
    }

    private ProductivityMetricsResponse toResponse(ProductivityMetrics m) {
        return ProductivityMetricsResponse.builder()
                .id(m.getId())
                .date(m.getDate())
                .focusTimeMinutes(m.getFocusTimeMinutes())
                .tasksCompleted(m.getTasksCompleted())
                .deepWorkSessions(m.getDeepWorkSessions())
                .distractionsCount(m.getDistractionsCount())
                .createdAt(m.getCreatedAt())
                .build();
    }
}
