package com.lifesync.dto;

import com.lifesync.model.TaskStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TaskResponse {
    private UUID          id;
    private String        title;
    private String        description;
    private TaskStatus    status;
    private boolean       overdue;
    private LocalDateTime dueDate;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
