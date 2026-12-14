package com.samad.skillMapr_api.dto.Learning;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** An assigned learning path as seen by the collaborator, with per-step completion. */
public record MyLearningResponse(Long assignmentId, Long pathId, String title, String description,
                                 String targetSkillName, LocalDate dueDate, LocalDateTime assignedAt,
                                 LocalDateTime completedAt, List<Step> steps, int completedSteps, int totalSteps,
                                 int progressPercent, boolean overdue) {

    public record Step(Long id, int position, String title, String url, boolean done, LocalDateTime completedAt) {
    }
}
