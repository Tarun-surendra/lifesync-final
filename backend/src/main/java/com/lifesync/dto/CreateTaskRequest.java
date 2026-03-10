package com.lifesync.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CreateTaskRequest {
    @NotBlank @Size(max = 255)
    private String title;

    @Size(max = 2000)
    private String description;

    private LocalDateTime dueDate;
}
