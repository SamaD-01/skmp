package com.samad.skillMapr_api.controllers.api;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.samad.skillMapr_api.dto.Skill.SkillRequest;
import com.samad.skillMapr_api.dto.Skill.SkillResponse;
import com.samad.skillMapr_api.services.SkillService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Global skill catalogue: readable by any authenticated user, writable by SUPER_ADMIN (interim, Q5). */
@RestController
@RequestMapping("/api/skills")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Skills", description = "Skill catalogue")
public class SkillController {

    private final SkillService skillService;

    @GetMapping
    public ResponseEntity<List<SkillResponse>> getAll() {
        return ResponseEntity.ok(skillService.list());
    }

    @GetMapping("/category/{category}")
    public ResponseEntity<List<SkillResponse>> getByCategory(@PathVariable String category) {
        return ResponseEntity.ok(skillService.byCategory(category));
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<SkillResponse> create(@Valid @RequestBody SkillRequest request) {
        return ResponseEntity.ok(skillService.create(request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        skillService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
