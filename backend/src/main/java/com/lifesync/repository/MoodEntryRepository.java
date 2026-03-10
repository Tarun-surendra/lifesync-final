package com.lifesync.repository;

import com.lifesync.model.MoodEntry;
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
public interface MoodEntryRepository extends JpaRepository<MoodEntry, UUID> {

    @Query("SELECT m FROM MoodEntry m WHERE m.userId = :userId ORDER BY m.recordedAt DESC LIMIT 1")
    Optional<MoodEntry> findLatestByUserId(@Param("userId") UUID userId);

    @Query("SELECT m FROM MoodEntry m WHERE m.userId = :userId " +
           "AND DATE(m.recordedAt) BETWEEN :start AND :end ORDER BY m.recordedAt DESC")
    List<MoodEntry> findByUserIdAndDateBetween(
            @Param("userId") UUID userId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);

    Page<MoodEntry> findByUserIdOrderByRecordedAtDesc(UUID userId, Pageable pageable);
}
