package com.lifesync.dto;

import com.lifesync.model.MoodLevel;
import jakarta.validation.constraints.*;
import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class LogMoodRequest {
    @NotNull
    private MoodLevel moodLevel;

    @Size(max = 2000)
    private String journalNote;
}
