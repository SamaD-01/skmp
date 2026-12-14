package com.samad.skillMapr_api.dto.Experience;

import com.samad.skillMapr_api.models.Experience;

public record ExperienceResponse(Long id, String description, int yearsOfExperience, String level,
                                 Long userId, String userFullName, Long skillId, String skillName) {

    public static ExperienceResponse fromEntity(Experience e) {
        return new ExperienceResponse(e.getId(), e.getDescription(), e.getYearsOfExperience(), e.getLevel().name(),
                e.getUser().getId(), e.getUser().getFullName(), e.getSkill().getId(), e.getSkill().getName());
    }
}
