package com.lifesync.dto;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class WeeklyInsight {
    private String type;
    private String message;
}
