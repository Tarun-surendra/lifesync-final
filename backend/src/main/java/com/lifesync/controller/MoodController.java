package com.lifesync.controller;

import com.lifesync.dto.*;
import com.lifesync.security.UserPrincipal;
import com.lifesync.service.impl.MoodService;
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
@RequestMapping("/api/metrics/mood")
@RequiredArgsConstructor
@Tag(name = "Mood", description = "Log mood entries and journal notes")
@SecurityRequirement(name = "bearerAuth")
public class MoodController {

    private final MoodService moodService;

    @Operation(summary = "Log a mood entry")
    @ApiResponse(responseCode = "201", content = @Content(schema = @Schema(implementation = MoodEntryResponse.class)))
    @PostMapping
    public ResponseEntity<MoodEntryResponse> log(
            @Parameter(hidden = true) @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody LogMoodRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(moodService.logMood(principal.getUserId(), request));
    }

    @Operation(summary = "Get latest mood entry")
    @GetMapping("/latest")
    public ResponseEntity<MoodEntryResponse> getLatest(
            @Parameter(hidden = true) @AuthenticationPrincipal UserPrincipal principal) {
        return moodService.getLatest(principal.getUserId())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    @Operation(summary = "Get mood history (paginated)")
    @GetMapping("/history")
    public ResponseEntity<Page<MoodEntryResponse>> getHistory(
            @Parameter(hidden = true) @AuthenticationPrincipal UserPrincipal principal,
            org.springframework.data.domain.Pageable pageable) {
        return ResponseEntity.ok(moodService.getHistory(principal.getUserId(), pageable));
    }
}
