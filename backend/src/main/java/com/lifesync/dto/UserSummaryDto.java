package com.lifesync.dto;

import lombok.*;

import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class UserSummaryDto {
    private UUID   id;
    private String email;
    private String firstName;
    private String lastName;
}
