package com.lifesync.controller;

import com.lifesync.dto.*;
import com.lifesync.security.UserPrincipal;
import com.lifesync.service.impl.AnalyticsService;
import io.swagger.v3.oas.annotations.*;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics", description = "AI-powered scoring, trends, and recommendations")
@SecurityRequirement(name = "bearerAuth")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @Operation(summary = "Get dashboard summary",
               description = "Health, productivity, and mood scores with trends. Cached for 5 minutes.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = DashboardResponse.class))),
            @ApiResponse(responseCode = "204", description = "No data yet")
    })
    @GetMapping("/dashboard")
    public ResponseEntity<DashboardResponse> getDashboard(
            @Parameter(hidden = true) @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(analyticsService.getDashboard(principal.getUserId()));
    }

    @Operation(summary = "Get weekly report",
               description = "7-day breakdown with per-category averages and AI insights.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = WeeklyReportResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid date range")
    })
    @GetMapping("/weekly")
    public ResponseEntity<WeeklyReportResponse> getWeekly(
            @Parameter(hidden = true) @AuthenticationPrincipal UserPrincipal principal,
            @Parameter(description = "Start date (ISO), defaults to 7 days ago")
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "End date (ISO), defaults to today")
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(analyticsService.getWeeklyReport(principal.getUserId(), startDate, endDate));
    }

    @Operation(summary = "Get AI recommendations",
               description = "Prioritized recommendations sorted HIGH → MEDIUM → LOW.")
    @ApiResponse(responseCode = "200", content = @Content(schema = @Schema(implementation = RecommendationsResponse.class)))
    @GetMapping("/recommendations")
    public ResponseEntity<RecommendationsResponse> getRecommendations(
            @Parameter(hidden = true) @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(analyticsService.getRecommendations(principal.getUserId()));
    }

    @Operation(summary = "Get paginated score history",
               description = "Valid categories: health | productivity | mood. Max page size 100.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Paginated results"),
            @ApiResponse(responseCode = "400", description = "Invalid category or page size > 100")
    })
    @GetMapping("/history/{category}")
    public ResponseEntity<Page<ScoreHistoryEntry>> getHistory(
            @Parameter(hidden = true) @AuthenticationPrincipal UserPrincipal principal,
            @Parameter(description = "health | productivity | mood") @PathVariable String category,
            org.springframework.data.domain.Pageable pageable) {
        return ResponseEntity.ok(analyticsService.getScoreHistory(principal.getUserId(), category, pageable));
    }
}
