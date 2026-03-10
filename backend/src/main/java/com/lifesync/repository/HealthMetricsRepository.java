package com.lifesync.repository;

import com.lifesync.model.HealthMetrics;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface HealthMetricsRepository extends JpaRepository<HealthMetrics, UUID> {

    @Query("SELECT h FROM HealthMetrics h WHERE h.userId = :userId ORDER BY h.date DESC LIMIT 1")
    Optional<HealthMetrics> findLatestByUserId(@Param("userId") UUID userId);

    Optional<HealthMetrics> findByUserIdAndDate(UUID userId, LocalDate date);

    List<HealthMetrics> findByUserIdAndDateBetweenOrderByDateDesc(
            UUID userId, LocalDate start, LocalDate end);

    default List<HealthMetrics> findByUserIdAndDateBetween(UUID userId, LocalDate start, LocalDate end) {
        return findByUserIdAndDateBetweenOrderByDateDesc(userId, start, end);
    }

    Page<HealthMetrics> findByUserIdOrderByDateDesc(UUID userId, Pageable pageable);
}
