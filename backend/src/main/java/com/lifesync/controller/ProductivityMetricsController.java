package com.lifesync.controller;

import com.lifesync.dto.*;
import com.lifesync.security.UserPrincipal;
import com.lifesync.service.impl.ProductivityMetricsService;
import io.swagger.v3.oas.annotations.*;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/metrics/productivity")
@RequiredArgsConstructor
@Tag(name = "Productivity Metrics", description = "Log and retrieve productivity data")
@SecurityRequirement(name = "bearerAuth")
public class ProductivityMetricsController {

    private final ProductivityMetricsService productivityMetricsService;

    @Operation(summary = "Log productivity metrics")
    @ApiResponse(responseCode = "201", content = @Content(schema = @Schema(implementation = ProductivityMetricsResponse.class)))
    @PostMapping
    public ResponseEntity<ProductivityMetricsResponse> log(
            @Parameter(hidden = true) @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody LogProductivityMetricsRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productivityMetricsService.logMetrics(principal.getUserId(), request));
    }

    @Operation(summary = "Get today's productivity metrics")
    @GetMapping("/today")
    public ResponseEntity<ProductivityMetricsResponse> getToday(
            @Parameter(hidden = true) @AuthenticationPrincipal UserPrincipal principal) {
        return productivityMetricsService.getTodayMetrics(principal.getUserId())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }
}
