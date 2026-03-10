package com.lifesync.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.Map;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class ErrorResponse {
    private String             error;
    private String             message;
    private int                status;
    private LocalDateTime      timestamp;
    private String             path;
    private Map<String,String> fieldErrors;
}
