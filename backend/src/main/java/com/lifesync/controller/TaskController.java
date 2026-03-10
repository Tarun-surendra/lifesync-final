package com.lifesync.controller;

import com.lifesync.dto.*;
import com.lifesync.security.UserPrincipal;
import com.lifesync.service.impl.TaskService;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@Tag(name = "Tasks", description = "CRUD task management")
@SecurityRequirement(name = "bearerAuth")
public class TaskController {

    private final TaskService taskService;

    @Operation(summary = "List all tasks")
    @GetMapping
    public ResponseEntity<List<TaskResponse>> list(
            @Parameter(hidden = true) @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(taskService.getUserTasks(principal.getUserId()));
    }

    @Operation(summary = "Create a task")
    @ApiResponse(responseCode = "201", content = @Content(schema = @Schema(implementation = TaskResponse.class)))
    @PostMapping
    public ResponseEntity<TaskResponse> create(
            @Parameter(hidden = true) @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateTaskRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(taskService.createTask(principal.getUserId(), request));
    }

    @Operation(summary = "Update a task")
    @PutMapping("/{taskId}")
    public ResponseEntity<TaskResponse> update(
            @Parameter(hidden = true) @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateTaskRequest request) {
        return ResponseEntity.ok(taskService.updateTask(principal.getUserId(), taskId, request));
    }

    @Operation(summary = "Delete a task")
    @ApiResponse(responseCode = "204", description = "Task deleted")
    @DeleteMapping("/{taskId}")
    public ResponseEntity<Void> delete(
            @Parameter(hidden = true) @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID taskId) {
        taskService.deleteTask(principal.getUserId(), taskId);
        return ResponseEntity.noContent().build();
    }
}
