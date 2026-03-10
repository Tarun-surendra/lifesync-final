package com.lifesync.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;
import java.math.BigDecimal;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class UserProfileResponse {
    private UUID      id;
    private String    email;
    private String    firstName;
    private String    lastName;
    private Integer   age;
    private String    gender;
    private BigDecimal    weightKg;
    private BigDecimal    heightCm;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
