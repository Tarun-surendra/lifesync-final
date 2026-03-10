package com.lifesync.dto;

import lombok.*;

import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class Recommendation {
    private UUID   id;
    private String category;
    private String priority;
    private String action;
    private String rationale;
    private Integer estimatedImpact;
}
