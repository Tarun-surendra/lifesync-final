package com.lifesync.dto;

import com.lifesync.model.TaskStatus;
import lombok.*;

import java.time.LocalDateTime;
import jakarta.validation.constraints.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class UpdateTaskRequest {
    @Size(max = 255)  private String      title;
    @Size(max = 2000) private String      description;
    private TaskStatus    status;
    private LocalDateTime dueDate;
}
