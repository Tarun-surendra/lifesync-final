package com.lifesync.repository;

import com.lifesync.model.ScoreHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ScoreHistoryRepository extends JpaRepository<ScoreHistory, UUID> {

    Page<ScoreHistory> findByUserIdAndCategoryOrderByComputedAtDesc(
            UUID userId, String category, org.springframework.data.domain.Pageable pageable);

    List<ScoreHistory> findByUserIdAndCategoryAndComputedAtBetween(
            UUID userId, String category, LocalDateTime start, LocalDateTime end);

    @Query("SELECT AVG(s.score) FROM ScoreHistory s WHERE s.userId = :userId " +
           "AND s.category = :category AND s.computedAt >= :since")
    Optional<Double> findAverageScore(
            @Param("userId") UUID userId,
            @Param("category") String category,
            @Param("since") LocalDateTime since);
}
