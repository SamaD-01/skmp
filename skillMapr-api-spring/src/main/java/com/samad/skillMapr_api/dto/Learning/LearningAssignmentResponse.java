package com.samad.skillMapr_api.dto.Learning;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Progress of one collaborator on one path (Company Administrator view). */
public record LearningAssignmentResponse(Long id, Long pathId, String pathTitle, Long userId, String userFullName,
                                         String userEmail, LocalDate dueDate, LocalDateTime assignedAt,
                                         LocalDateTime completedAt, int completedSteps, int totalSteps,
                                         int progressPercent, boolean overdue) {
}
