package com.lifesync.repository;

import com.lifesync.model.ProductivityMetrics;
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
public interface ProductivityMetricsRepository extends JpaRepository<ProductivityMetrics, UUID> {

    @Query("SELECT p FROM ProductivityMetrics p WHERE p.userId = :userId ORDER BY p.date DESC LIMIT 1")
    Optional<ProductivityMetrics> findLatestByUserId(@Param("userId") UUID userId);

    Optional<ProductivityMetrics> findByUserIdAndDate(UUID userId, LocalDate date);

    List<ProductivityMetrics> findByUserIdAndDateBetweenOrderByDateDesc(
            UUID userId, LocalDate start, LocalDate end);

    default List<ProductivityMetrics> findByUserIdAndDateBetween(UUID userId, LocalDate start, LocalDate end) {
        return findByUserIdAndDateBetweenOrderByDateDesc(userId, start, end);
    }

    Page<ProductivityMetrics> findByUserIdOrderByDateDesc(UUID userId, Pageable pageable);
}
