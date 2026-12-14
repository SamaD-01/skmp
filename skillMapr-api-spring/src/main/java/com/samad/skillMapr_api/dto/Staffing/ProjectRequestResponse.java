package com.samad.skillMapr_api.dto.Staffing;

import com.samad.skillMapr_api.models.ProjectRequest;

import java.time.LocalDateTime;

public record ProjectRequestResponse(Long id, Long projectId, String projectName, Long userId, String userFullName,
                                     String userEmail, String status, String message, String decisionReason,
                                     String decidedByName, LocalDateTime decidedAt, LocalDateTime createdAt) {

    public static ProjectRequestResponse fromEntity(ProjectRequest r) {
        var by = r.getDecidedBy();
        return new ProjectRequestResponse(r.getId(), r.getProject().getId(), r.getProject().getName(),
                r.getUser().getId(), r.getUser().getFullName(), r.getUser().getEmail(), r.getStatus().name(),
                r.getMessage(), r.getDecisionReason(), by != null ? by.getFullName() : null, r.getDecidedAt(),
                r.getCreatedAt());
    }
}
