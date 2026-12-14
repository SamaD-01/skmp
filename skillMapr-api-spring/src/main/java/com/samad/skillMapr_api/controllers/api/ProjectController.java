package com.samad.skillMapr_api.controllers.api;

import io.swagger.v3.oas.annotations.Operation;
import com.samad.skillMapr_api.services.StaffingService;
import com.samad.skillMapr_api.dto.Staffing.*;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.samad.skillMapr_api.dto.Project.ProjectCreateRequest;
import com.samad.skillMapr_api.dto.Project.ProjectResponse;
import com.samad.skillMapr_api.dto.Project.ProjectUpdateRequest;
import com.samad.skillMapr_api.services.ProjectService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Company-scoped project management (Company Administrator). */
@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
@PreAuthorize("hasRole('COMPANY_ADMIN')")
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Projects", description = "Projets de l'entreprise")
public class ProjectController {

    private final ProjectService projectService;
    private final StaffingService staffingService;

    @PostMapping
    public ResponseEntity<ProjectResponse> createProject(@Valid @RequestBody ProjectCreateRequest request) {
        return ResponseEntity.ok(projectService.createProject(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProjectResponse> updateProject(@PathVariable Long id, @Valid @RequestBody ProjectUpdateRequest request) {
        return ResponseEntity.ok(projectService.updateProject(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProject(@PathVariable Long id) {
        projectService.deleteProject(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<ProjectResponse>> getAllProjects(@RequestParam(defaultValue = "0") int page,
                                                                @RequestParam(defaultValue = "10") int size,
                                                                @RequestParam(defaultValue = "name") String sortBy,
                                                                @RequestParam(defaultValue = "asc") String sortDir) {
        return ResponseEntity.ok(projectService.list(page, size, sortBy, sortDir));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectResponse> getProjectById(@PathVariable Long id) {
        return ResponseEntity.ok(projectService.findById(id));
    }

    @GetMapping("/search")
    public ResponseEntity<List<ProjectResponse>> searchProjects(@RequestParam String q,
                                                                @RequestParam(defaultValue = "0") int page,
                                                                @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(projectService.searchProjects(q, page, size));
    }

    @PostMapping("/{id}/skills/{skillId}")
    public ResponseEntity<ProjectResponse> addRequiredSkill(@PathVariable Long id, @PathVariable Long skillId) {
        return ResponseEntity.ok(projectService.addRequiredSkill(id, skillId));
    }

    @DeleteMapping("/{id}/skills/{skillId}")
    public ResponseEntity<ProjectResponse> removeRequiredSkill(@PathVariable Long id, @PathVariable Long skillId) {
        return ResponseEntity.ok(projectService.removeRequiredSkill(id, skillId));
    }

    // ---- staffing: join requests and assignments ----

    @GetMapping("/requests")
    @Operation(summary = "Join requests of the company (default: PENDING, oldest first)")
    public ResponseEntity<List<ProjectRequestResponse>> companyRequests(@RequestParam(required = false) String status) {
        return ResponseEntity.ok(staffingService.companyRequests(status));
    }

    @PostMapping("/requests/{requestId}/approve")
    @Operation(summary = "Approve a pending join request (creates the assignment)")
    public ResponseEntity<ProjectRequestResponse> approve(@PathVariable Long requestId,
                                                          @Valid @RequestBody(required = false) DecisionRequest body) {
        return ResponseEntity.ok(staffingService.approve(requestId, body == null ? null : body.reason()));
    }

    @PostMapping("/requests/{requestId}/reject")
    public ResponseEntity<ProjectRequestResponse> reject(@PathVariable Long requestId,
                                                         @Valid @RequestBody(required = false) DecisionRequest body) {
        return ResponseEntity.ok(staffingService.reject(requestId, body == null ? null : body.reason()));
    }

    @GetMapping("/{id}/requests")
    public ResponseEntity<List<ProjectRequestResponse>> projectRequests(@PathVariable Long id) {
        return ResponseEntity.ok(staffingService.projectRequests(id));
    }

    @GetMapping("/{id}/assignments")
    public ResponseEntity<List<ProjectAssignmentResponse>> assignments(@PathVariable Long id) {
        return ResponseEntity.ok(staffingService.assignments(id));
    }

    @PostMapping("/{id}/assignments")
    @Operation(summary = "Assign a company member directly")
    public ResponseEntity<ProjectAssignmentResponse> assign(@PathVariable Long id, @Valid @RequestBody AssignRequest body) {
        return ResponseEntity.ok(staffingService.assign(id, body.userId()));
    }

    @DeleteMapping("/{id}/assignments/{userId}")
    public ResponseEntity<Void> unassign(@PathVariable Long id, @PathVariable Long userId) {
        staffingService.unassign(id, userId);
        return ResponseEntity.noContent().build();
    }
}
