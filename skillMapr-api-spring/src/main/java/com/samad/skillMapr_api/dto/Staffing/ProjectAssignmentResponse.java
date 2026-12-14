package com.samad.skillMapr_api.dto.Staffing;

import com.samad.skillMapr_api.models.ProjectAssignment;

import java.time.LocalDateTime;

public record ProjectAssignmentResponse(Long id, Long projectId, Long userId, String userFullName, String userEmail,
                                        String assignedByName, LocalDateTime assignedAt) {

    public static ProjectAssignmentResponse fromEntity(ProjectAssignment a) {
        var by = a.getAssignedBy();
        return new ProjectAssignmentResponse(a.getId(), a.getProject().getId(), a.getUser().getId(),
                a.getUser().getFullName(), a.getUser().getEmail(), by != null ? by.getFullName() : null,
                a.getAssignedAt());
    }
}
