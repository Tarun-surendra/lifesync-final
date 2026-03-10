package com.lifesync.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;

@Data @NoArgsConstructor @AllArgsConstructor
public class UpdateProfileRequest {
    @Size(max = 100) private String  firstName;
    @Size(max = 100) private String  lastName;
    @Min(1) @Max(150) private Integer age;
    private String  gender;
    @DecimalMin("20.0") @DecimalMax("500.0") private BigDecimal weightKg;
    @DecimalMin("50.0") @DecimalMax("300.0") private BigDecimal heightCm;
}
