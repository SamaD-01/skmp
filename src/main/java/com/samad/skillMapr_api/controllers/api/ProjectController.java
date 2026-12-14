package com.samad.skillMapr_api.controllers.api;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.samad.skillMapr_api.dto.Project.ProjectCreateRequest;
import com.samad.skillMapr_api.dto.Project.ProjectResponse;
import com.samad.skillMapr_api.dto.Project.ProjectUpdateRequest;
import com.samad.skillMapr_api.models.Company;
import com.samad.skillMapr_api.models.Project;
import com.samad.skillMapr_api.repositories.ProjectRepository;
import com.samad.skillMapr_api.services.ProjectService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "Project Management", description = "API pour la gestion des projets")
@SecurityRequirement(name = "Bearer Authentication")
public class ProjectController {

    private final ProjectService projectService;
    private final ProjectRepository projectRepository;

    @PostMapping
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    @Operation(
        summary = "Créer un nouveau projet",
        description = "Permet de créer un nouveau projet. Réservé aux COMPANY_ADMIN."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Projet créé avec succès",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ProjectResponse.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Données d'entrée invalides",
            content = @Content
        )
    })
    public ResponseEntity<ProjectResponse> createProject(
        @Parameter(description = "Données du projet à créer", required = true)
        @Valid @RequestBody ProjectCreateRequest request,
        Authentication authentication
    ) {
        Project project = projectService.createProject(request, authentication);
        return ResponseEntity.ok(ProjectResponse.fromEntity(project));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    @Operation(
        summary = "Modifier un projet",
        description = "Met à jour les informations d'un projet existant. Réservé aux COMPANY_ADMIN."
    )
    public ResponseEntity<ProjectResponse> updateProject(
        @Parameter(description = "ID du projet à modifier", required = true)
        @PathVariable Long id,
        @Parameter(description = "Nouvelles données du projet", required = true)
        @Valid @RequestBody ProjectUpdateRequest request,
        Authentication authentication
    ) {
        Project project = projectService.updateProject(id, request, authentication);
        return ResponseEntity.ok(ProjectResponse.fromEntity(project));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    @Operation(
        summary = "Supprimer un projet",
        description = "Supprime définitivement un projet du système. Réservé aux COMPANY_ADMIN."
    )
    public ResponseEntity<Void> deleteProject(
        @Parameter(description = "ID du projet à supprimer", required = true)
        @PathVariable Long id,
        Authentication authentication
    ) {
        projectService.deleteProject(id, authentication);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    @Operation(
        summary = "Récupérer tous les projets de l'entreprise",
        description = "Retourne la liste des projets de l'entreprise connectée avec pagination."
    )
    public ResponseEntity<List<ProjectResponse>> getAllProjects(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(defaultValue = "name") String sortBy,
        @RequestParam(defaultValue = "asc") String sortDir,
        Authentication authentication
    ) {
        Sort sort = sortDir.equalsIgnoreCase("desc") ? 
            Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        
        Pageable pageable = PageRequest.of(page, size, sort);
        
        // Récupérer l'entreprise connectée
        Company company = (Company) authentication.getPrincipal();
        Page<Project> projects = projectRepository.findByCompanyId(company.getId(), pageable);
        
        List<ProjectResponse> response = projects.getContent().stream()
            .map(ProjectResponse::fromEntity)
            .toList();
            
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    @Operation(summary = "Récupérer un projet par ID")
    public ResponseEntity<ProjectResponse> getProjectById(
        @PathVariable Long id,
        Authentication authentication
    ) {
        Project project = projectService.findById(id, authentication);
        return ResponseEntity.ok(ProjectResponse.fromEntity(project));
    }

    @GetMapping("/search")
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    @Operation(summary = "Rechercher des projets")
    public ResponseEntity<List<ProjectResponse>> searchProjects(
        @RequestParam String q,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        Authentication authentication
    ) {
        Pageable pageable = PageRequest.of(page, size);
        List<Project> projects = projectService.searchProjects(q, pageable, authentication);
        
        List<ProjectResponse> response = projects.stream()
            .map(ProjectResponse::fromEntity)
            .toList();
            
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/skills/{skillId}")
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    @Operation(summary = "Ajouter une compétence requise au projet")
    public ResponseEntity<ProjectResponse> addRequiredSkill(
        @PathVariable Long id,
        @PathVariable Long skillId,
        Authentication authentication
    ) {
        Project project = projectService.addRequiredSkill(id, skillId, authentication);
        return ResponseEntity.ok(ProjectResponse.fromEntity(project));
    }

    @DeleteMapping("/{id}/skills/{skillId}")
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    @Operation(summary = "Retirer une compétence requise du projet")
    public ResponseEntity<ProjectResponse> removeRequiredSkill(
        @PathVariable Long id,
        @PathVariable Long skillId,
        Authentication authentication
    ) {
        Project project = projectService.removeRequiredSkill(id, skillId, authentication);
        return ResponseEntity.ok(ProjectResponse.fromEntity(project));
    }
}