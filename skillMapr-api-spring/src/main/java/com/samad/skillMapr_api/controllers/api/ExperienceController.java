package com.samad.skillMapr_api.controllers.api;

import com.samad.skillMapr_api.dto.Experience.ReviewRequest;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.samad.skillMapr_api.dto.Experience.ExperienceRequest;
import com.samad.skillMapr_api.dto.Experience.ExperienceResponse;
import com.samad.skillMapr_api.services.ExperienceService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Tenant users' experiences. Ownership and company scope are enforced in {@link ExperienceService}. */
@RestController
@RequestMapping("/api/experiences")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('COMPANY_ADMIN','USER')")
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Skill declarations", description = "Self-declared skills and their validation")
public class ExperienceController {

    private final ExperienceService experienceService;

    @GetMapping
    public ResponseEntity<List<ExperienceResponse>> getAll() {
        return ResponseEntity.ok(experienceService.list());
    }

    @GetMapping("/mine")
    public ResponseEntity<List<ExperienceResponse>> mine() {
        return ResponseEntity.ok(experienceService.mine());
    }

    @GetMapping("/pending")
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    public ResponseEntity<List<ExperienceResponse>> pending() {
        return ResponseEntity.ok(experienceService.pending());
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    public ResponseEntity<ExperienceResponse> approve(@PathVariable Long id) {
        return ResponseEntity.ok(experienceService.approve(id));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    public ResponseEntity<ExperienceResponse> reject(@PathVariable Long id,
                                                     @Valid @RequestBody(required = false) ReviewRequest request) {
        return ResponseEntity.ok(experienceService.reject(id, request == null ? null : request.reason()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ExperienceResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(experienceService.get(id));
    }

    @PostMapping
    public ResponseEntity<ExperienceResponse> create(@Valid @RequestBody ExperienceRequest request) {
        return ResponseEntity.ok(experienceService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ExperienceResponse> update(@PathVariable Long id, @Valid @RequestBody ExperienceRequest request) {
        return ResponseEntity.ok(experienceService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        experienceService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<ExperienceResponse>> getByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(experienceService.byUser(userId));
    }

    @GetMapping("/skill/{skillId}")
    public ResponseEntity<List<ExperienceResponse>> getBySkill(@PathVariable Long skillId) {
        return ResponseEntity.ok(experienceService.bySkill(skillId));
    }
}
