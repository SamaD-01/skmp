package com.samad.skillMapr_api.dto.Learning;

import com.samad.skillMapr_api.models.LearningPath;

import java.time.LocalDateTime;
import java.util.List;

public record LearningPathResponse(Long id, String title, String description, Long targetSkillId,
                                   String targetSkillName, List<StepResponse> steps, long assignedCount,
                                   long completedCount, LocalDateTime createdAt) {

    public record StepResponse(Long id, int position, String title, String url) {
    }

    public static LearningPathResponse fromEntity(LearningPath p, long assigned, long completed) {
        var skill = p.getTargetSkill();
        return new LearningPathResponse(p.getId(), p.getTitle(), p.getDescription(),
                skill != null ? skill.getId() : null, skill != null ? skill.getName() : null,
                p.getSteps().stream().map(s -> new StepResponse(s.getId(), s.getPosition(), s.getTitle(), s.getUrl())).toList(),
                assigned, completed, p.getCreatedAt());
    }
}
