package com.samad.skillMapr_api.controllers.api;

import com.samad.skillMapr_api.dto.Learning.AssignLearningRequest;
import com.samad.skillMapr_api.dto.Learning.LearningAssignmentResponse;
import com.samad.skillMapr_api.dto.Learning.LearningPathRequest;
import com.samad.skillMapr_api.dto.Learning.LearningPathResponse;
import com.samad.skillMapr_api.services.LearningService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Company-scoped learning paths (Company Administrator). */
@RestController
@RequestMapping("/api/learning-paths")
@RequiredArgsConstructor
@PreAuthorize("hasRole('COMPANY_ADMIN')")
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Learning paths", description = "Learning paths and their assignment")
public class LearningPathController {

    private final LearningService learningService;

    @GetMapping
    public ResponseEntity<List<LearningPathResponse>> list() {
        return ResponseEntity.ok(learningService.list());
    }

    @GetMapping("/{id}")
    public ResponseEntity<LearningPathResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(learningService.get(id));
    }

    @PostMapping
    public ResponseEntity<LearningPathResponse> create(@Valid @RequestBody LearningPathRequest request) {
        return ResponseEntity.ok(learningService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LearningPathResponse> update(@PathVariable Long id, @Valid @RequestBody LearningPathRequest request) {
        return ResponseEntity.ok(learningService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        learningService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/assignments")
    public ResponseEntity<List<LearningAssignmentResponse>> assignments(@PathVariable Long id) {
        return ResponseEntity.ok(learningService.assignments(id));
    }

    @PostMapping("/{id}/assignments")
    public ResponseEntity<List<LearningAssignmentResponse>> assign(@PathVariable Long id,
                                                                   @Valid @RequestBody AssignLearningRequest request) {
        return ResponseEntity.ok(learningService.assign(id, request.userIds(), request.dueDate()));
    }

    @DeleteMapping("/{id}/assignments/{userId}")
    public ResponseEntity<Void> unassign(@PathVariable Long id, @PathVariable Long userId) {
        learningService.unassign(id, userId);
        return ResponseEntity.noContent().build();
    }
}
