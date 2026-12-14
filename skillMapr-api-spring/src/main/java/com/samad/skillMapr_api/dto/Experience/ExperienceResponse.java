package com.samad.skillMapr_api.dto.Experience;

import com.samad.skillMapr_api.models.Experience;

import java.time.LocalDateTime;

/** A collaborator's declared skill and its validation state. Only APPROVED counts as certified. */
public record ExperienceResponse(Long id, String description, int yearsOfExperience, String level,
                                 Long userId, String userFullName, Long skillId, String skillName,
                                 String skillCategory, String status, String rejectionReason,
                                 String reviewedByName, LocalDateTime reviewedAt,
                                 LocalDateTime createdAt, LocalDateTime updatedAt) {

    public static ExperienceResponse fromEntity(Experience e) {
        var reviewer = e.getReviewedBy();
        return new ExperienceResponse(e.getId(), e.getDescription(), e.getYearsOfExperience(), e.getLevel().name(),
                e.getUser().getId(), e.getUser().getFullName(), e.getSkill().getId(), e.getSkill().getName(),
                e.getSkill().getCategory(), e.getStatus().name(), e.getRejectionReason(),
                reviewer != null ? reviewer.getFullName() : null, e.getReviewedAt(),
                e.getCreatedAt(), e.getUpdatedAt());
    }
}
