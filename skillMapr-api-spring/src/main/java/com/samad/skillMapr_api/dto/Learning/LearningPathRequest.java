package com.samad.skillMapr_api.dto.Learning;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Create/replace a learning path. Steps are given in order; on update, a step with an {@code id}
 * keeps its identity (and collaborators' progress on it), steps omitted are removed.
 */
public record LearningPathRequest(
        @NotBlank @Size(max = 150) String title,
        @Size(max = 2000) String description,
        Long targetSkillId,
        @NotEmpty(message = "A learning path needs at least one step") @Size(max = 100) @Valid List<Step> steps) {

    public record Step(
            Long id,
            @NotBlank @Size(max = 200) String title,
            // Only web links: blocks javascript:/data: URLs that would execute when clicked.
            @Size(max = 1000) @Pattern(regexp = "^$|^https?://\\S+$", message = "Link must start with http:// or https://")
            String url) {
    }
}
