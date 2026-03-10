package com.lifesync.controller;

import com.lifesync.dto.*;
import com.lifesync.security.UserPrincipal;
import com.lifesync.service.impl.HealthMetricsService;
import io.swagger.v3.oas.annotations.*;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/metrics/health")
@RequiredArgsConstructor
@Tag(name = "Health Metrics", description = "Log and retrieve health data")
@SecurityRequirement(name = "bearerAuth")
public class HealthMetricsController {

    private final HealthMetricsService healthMetricsService;

    @Operation(summary = "Log health metrics", description = "One record per day — re-submitting updates today's entry.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", content = @Content(schema = @Schema(implementation = HealthMetricsResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error")
    })
    @PostMapping
    public ResponseEntity<HealthMetricsResponse> log(
            @Parameter(hidden = true) @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody LogHealthMetricsRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(healthMetricsService.logMetrics(principal.getUserId(), request));
    }

    @Operation(summary = "Get today's health metrics")
    @ApiResponses({
            @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = HealthMetricsResponse.class))),
            @ApiResponse(responseCode = "204", description = "No entry for today")
    })
    @GetMapping("/today")
    public ResponseEntity<HealthMetricsResponse> getToday(
            @Parameter(hidden = true) @AuthenticationPrincipal UserPrincipal principal) {
        return healthMetricsService.getTodayMetrics(principal.getUserId())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    @Operation(summary = "Get paginated health history")
    @ApiResponse(responseCode = "200", description = "Paginated results")
    @GetMapping("/history")
    public ResponseEntity<Page<HealthMetricsResponse>> getHistory(
            @Parameter(hidden = true) @AuthenticationPrincipal UserPrincipal principal,
            org.springframework.data.domain.Pageable pageable) {
        return ResponseEntity.ok(healthMetricsService.getHistory(principal.getUserId(), pageable));
    }
}
