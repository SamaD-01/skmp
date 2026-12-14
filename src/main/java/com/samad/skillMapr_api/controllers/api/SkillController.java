package com.samad.skillMapr_api.controllers.api;

import com.samad.skillMapr_api.models.Skill;
import com.samad.skillMapr_api.repositories.SkillRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/skills")
@Tag(name = "Skills Management", description = "API for managing skills in the SkillMapr platform")
@SecurityRequirement(name = "Bearer Authentication")
public class SkillController {

    @Autowired
    private SkillRepository skillRepository;

    @GetMapping
    @Operation(
        summary = "Get all skills",
        description = "Retrieves a complete list of all skills available in the system. No authentication required."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Successfully retrieved all skills",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(schema = @Schema(implementation = Skill.class))
            )
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Internal server error",
            content = @Content
        )
    })
    public ResponseEntity<List<Skill>> getAll() {
        List<Skill> skills = skillRepository.findAll();
        return ResponseEntity.ok(skills);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('COMPANY_ADMIN')")
    @Operation(
        summary = "Create a new skill",
        description = "Creates a new skill in the system. Accessible by administrators and company administrators."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Skill created successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = Skill.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid skill data provided",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Authentication required",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Access denied - Admin or Company Admin role required",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "409",
            description = "Skill with this name already exists",
            content = @Content
        )
    })
    public ResponseEntity<Skill> create(
        @Parameter(description = "Skill data for creating new skill", required = true)
        @Valid @RequestBody Skill skill
    ) {
        Skill savedSkill = skillRepository.save(skill);
        return ResponseEntity.ok(savedSkill);
    }

    @GetMapping("/category/{category}")
    @Operation(
        summary = "Get skills by category",
        description = "Retrieves all skills that belong to a specific category. No authentication required."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Successfully retrieved skills for the category",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(schema = @Schema(implementation = Skill.class))
            )
        ),
        @ApiResponse(
            responseCode = "404",
            description = "No skills found for the specified category",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid category parameter",
            content = @Content
        )
    })
    public ResponseEntity<List<Skill>> getByCategory(
        @Parameter(
            description = "Category name to filter skills by", 
            required = true, 
            example = "Programming"
        )
        @PathVariable String category
    ) {
        List<Skill> skills = skillRepository.findByCategory(category);
        if (skills.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(skills);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
        summary = "Delete skill",
        description = "Permanently deletes a skill from the system. Only accessible by administrators."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "204",
            description = "Skill deleted successfully",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Skill not found with the provided ID",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Authentication required",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Access denied - Admin role required",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "409",
            description = "Cannot delete skill - it's being used by existing experiences",
            content = @Content
        )
    })
    public ResponseEntity<Void> delete(
        @Parameter(description = "Skill ID to delete", required = true, example = "1")
        @PathVariable Long id
    ) {
        if (!skillRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        skillRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
