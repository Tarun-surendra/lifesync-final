package com.lifesync.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class RecommendationsResponse {
    private List<Recommendation> recommendations;
    private LocalDateTime        generatedAt;
}
