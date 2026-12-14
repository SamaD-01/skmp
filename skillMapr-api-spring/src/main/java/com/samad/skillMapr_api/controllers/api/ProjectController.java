package com.samad.skillMapr_api.controllers.api;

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
}
