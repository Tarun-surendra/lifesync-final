package com.lifesync.repository;

import com.lifesync.model.Task;
import com.lifesync.model.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface TaskRepository extends JpaRepository<Task, UUID> {

    List<Task> findByUserIdOrderByCreatedAtDesc(UUID userId);

    List<Task> findByUserIdAndStatus(UUID userId, TaskStatus status);

    @Query("SELECT t FROM Task t WHERE t.userId = :userId " +
           "AND (t.createdAt BETWEEN :start AND :end OR t.dueDate BETWEEN :start AND :end)")
    List<Task> findByUserIdAndDateRange(
            @Param("userId") UUID userId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query("SELECT t FROM Task t WHERE t.userId = :userId " +
           "AND t.dueDate < :now AND t.status NOT IN ('COMPLETED','CANCELLED')")
    List<Task> findOverdueByUserId(@Param("userId") UUID userId, @Param("now") LocalDateTime now);

    Page<Task> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);
}
