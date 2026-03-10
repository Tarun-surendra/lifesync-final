package com.lifesync.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Data @NoArgsConstructor @AllArgsConstructor
public class DeleteAccountRequest {
    @NotBlank
    private String confirmPassword;
}
