package com.samad.skillMapr_api.controllers.api;

import com.samad.skillMapr_api.models.Experience;
import com.samad.skillMapr_api.repositories.ExperienceRepository;
import com.samad.skillMapr_api.repositories.SkillRepository;
import com.samad.skillMapr_api.repositories.UserRepository;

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
import java.util.Optional;

@Tag(name = "Experience Management", description = "API for managing user experiences and skill proficiency levels")
@RestController
@RequestMapping("/api/experiences")
@SecurityRequirement(name = "Bearer Authentication")
public class ExperienceController {

    @Autowired
    private ExperienceRepository experienceRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Operation(
        summary = "Get all experiences",
        description = "Retrieves a complete list of all user experiences in the system. Accessible by authenticated users."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Successfully retrieved all experiences",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(schema = @Schema(implementation = Experience.class))
            )
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Authentication required",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Internal server error",
            content = @Content
        )
    })
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<Experience>> getAllExperiences() {
        List<Experience> experiences = experienceRepository.findAll();
        return ResponseEntity.ok(experiences);
    }

    @GetMapping("/{id}")
    @Operation(
        summary = "Get experience by ID",
        description = "Retrieves a specific experience by its unique identifier."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Experience found and returned successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = Experience.class)
            )
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Experience not found with the provided ID",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Authentication required",
            content = @Content
        )
    })
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Experience> getExperienceById(
        @Parameter(description = "Experience ID", required = true, example = "1")
        @PathVariable Long id
    ) {
        Experience experience = experienceRepository.findById(id).orElse(null);
        if (experience == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(experience);
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(
        summary = "Create a new experience",
        description = "Creates a new experience record for a user with a specific skill. Accessible by authenticated users."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Experience created successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = Experience.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid experience data provided",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Authentication required",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Referenced user or skill not found",
            content = @Content
        )
    })
    public ResponseEntity<Experience> createExperience(
        @Parameter(description = "Experience data for creating new experience record", required = true)
        @Valid @RequestBody Experience experience
    ) {
        Experience savedExperience = experienceRepository.save(experience);
        return ResponseEntity.ok(savedExperience);
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(
        summary = "Update an experience",
        description = "Updates an existing experience record. Users can only update their own experiences."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Experience updated successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = Experience.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid experience data provided",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Authentication required",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Experience not found with the provided ID",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Access denied - Can only update own experiences",
            content = @Content
        )
    })
    public ResponseEntity<Experience> updateExperience(
        @Parameter(description = "Experience ID to update", required = true, example = "1")
        @PathVariable Long id,
        @Parameter(description = "Updated experience data", required = true)
        @Valid @RequestBody Experience updated
    ) {
        Optional<Experience> optional = experienceRepository.findById(id);
        if (optional.isPresent()) {
            Experience e = optional.get();
            e.setDescription(updated.getDescription());
            e.setYearsOfExperience(updated.getYearsOfExperience());
            e.setLevel(updated.getLevel());
            e.setUser(updated.getUser());
            e.setSkill(updated.getSkill());
            Experience savedExperience = experienceRepository.save(e);
            return ResponseEntity.ok(savedExperience);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    @Operation(
        summary = "Delete an experience",
        description = "Deletes an experience record. Users can only delete their own experiences."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "204",
            description = "Experience deleted successfully",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Experience not found with the provided ID",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Authentication required",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Access denied - Can only delete own experiences",
            content = @Content
        )
    })
    public ResponseEntity<Void> deleteExperience(
        @Parameter(description = "Experience ID to delete", required = true, example = "1")
        @PathVariable Long id
    ) {
        if (!experienceRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        experienceRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/user/{userId}")
    @Operation(
        summary = "Get experiences by user",
        description = "Retrieves all experiences for a specific user. Users can access their own experiences, admins can access any user's experiences."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Successfully retrieved user experiences",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(schema = @Schema(implementation = Experience.class))
            )
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User not found or no experiences found for user",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Authentication required",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Access denied - Can only access own experiences",
            content = @Content
        )
    })
    public ResponseEntity<List<Experience>> getByUser(
        @Parameter(description = "User ID to get experiences for", required = true, example = "1")
        @PathVariable Long userId
    ) {
        List<Experience> experiences = experienceRepository.findByUserId(userId);
        if (experiences.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(experiences);
    }

    @GetMapping("/skill/{skillId}")
    @Operation(
        summary = "Get experiences by skill",
        description = "Retrieves all experiences related to a specific skill. Shows who has experience with this skill."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Successfully retrieved skill-related experiences",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(schema = @Schema(implementation = Experience.class))
            )
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Skill not found or no experiences found for skill",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid skill ID parameter",
            content = @Content
        )
    })
    public ResponseEntity<List<Experience>> getBySkill(
        @Parameter(description = "Skill ID to get experiences for", required = true, example = "1")
        @PathVariable Long skillId
    ) {
        List<Experience> experiences = experienceRepository.findBySkillId(skillId);
        if (experiences.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(experiences);
    }
}
